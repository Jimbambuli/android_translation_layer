package android.content.pm;

import android.util.Slog;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;

/**
 * Reads the signing certificates from the APK Signature Scheme v2/v3 block, for APKs that have
 * no v1 (JAR) signature. The signatures are not verified, only extracted.
 * <a href="https://source.android.com/docs/security/features/apksigning/v2#apk-signing-block">Source</a>
 */
final class ApkSigningBlock {
	private static final int ID_V2 = 0x7109871a;
	private static final int ID_V3 = 0xf05368c0;
	private static final int EOCD_SIZE = 22;

	/* where the APK Signing Block is (AOSP android.util.apk.SignatureInfo) */
	static final class Location {
		long signingBlockOffset;
		long centralDirOffset;
		long eocdOffset;
		byte[] eocd;
		ByteBuffer pairs; // the ID-value pairs of the block
	}

	static Location find(RandomAccessFile apk) throws java.io.IOException {
		// the end of central directory record tells where the central directory (and so the signing block before it) is
		byte[] tail = new byte[(int)Math.min(apk.length(), 0xffff + EOCD_SIZE)];
		apk.seek(apk.length() - tail.length);
		apk.readFully(tail);
		int eocd = tail.length - EOCD_SIZE;
		while (eocd >= 0 && ByteBuffer.wrap(tail).order(ByteOrder.LITTLE_ENDIAN).getInt(eocd) != 0x06054b50)
			eocd--;
		if (eocd < 0)
			return null;
		long centralDir = ByteBuffer.wrap(tail).order(ByteOrder.LITTLE_ENDIAN).getInt(eocd + 16) & 0xffffffffL;
		if (centralDir < 24)
			return null;

		// the block ends with: size (8 bytes), magic (16 bytes)
		byte[] footer = new byte[24];
		apk.seek(centralDir - footer.length);
		apk.readFully(footer);
		ByteBuffer footerBuf = ByteBuffer.wrap(footer).order(ByteOrder.LITTLE_ENDIAN);
		long size = footerBuf.getLong();
		if (footerBuf.getLong() != 0x20676953204b5041L || footerBuf.getLong() != 0x3234206b636f6c42L) // "APK Sig Block 42"
			return null;

		byte[] pairs = new byte[(int)(size - footer.length)];
		apk.seek(centralDir - size);
		apk.readFully(pairs);

		Location location = new Location();
		location.signingBlockOffset = centralDir - size - 8; // the block starts with its size too
		location.centralDirOffset = centralDir;
		location.eocdOffset = apk.length() - tail.length + eocd;
		location.eocd = java.util.Arrays.copyOfRange(tail, eocd, tail.length);
		location.pairs = ByteBuffer.wrap(pairs).order(ByteOrder.LITTLE_ENDIAN);
		return location;
	}

	// the value of the first pair that has one of the ids
	private static ByteBuffer findPair(Location location, int id1, int id2) {
		ByteBuffer buf = location.pairs.duplicate().order(ByteOrder.LITTLE_ENDIAN);
		while (buf.hasRemaining()) {
			ByteBuffer pair = slice(buf, (int)buf.getLong());
			int id = pair.getInt();
			if (id == id1 || id == id2)
				return pair;
		}
		return null;
	}

	static Signature[] readSignatures(String apkPath) {
		try (RandomAccessFile apk = new RandomAccessFile(apkPath, "r")) {
			Location location = find(apk);
			// v2 and v3 have the same signers layout, so use whichever is there
			ByteBuffer block = location != null ? findPair(location, ID_V2, ID_V3) : null;
			if (block != null)
				return readSigners(block);
		} catch (Exception e) { // I/O errors or a malformed block
			Slog.w("ApkSigningBlock", "Unable to read APK signing block of " + apkPath, e);
		}
		return null;
	}

	static final int CONTENT_DIGEST_CHUNKED_SHA256 = 1;
	static final int CONTENT_DIGEST_CHUNKED_SHA512 = 2;
	static final int CONTENT_DIGEST_VERITY_CHUNKED_SHA256 = 3;

	// AOSP ApkSigningBlockUtils.getSignatureAlgorithmContentDigestAlgorithm()
	private static int contentDigestAlgorithm(int sigAlgorithm) {
		switch (sigAlgorithm) {
			case 0x0101: // RSA_PSS_WITH_SHA256
			case 0x0103: // RSA_PKCS1_V1_5_WITH_SHA256
			case 0x0201: // ECDSA_WITH_SHA256
			case 0x0301: // DSA_WITH_SHA256
				return CONTENT_DIGEST_CHUNKED_SHA256;
			case 0x0102: // RSA_PSS_WITH_SHA512
			case 0x0104: // RSA_PKCS1_V1_5_WITH_SHA512
			case 0x0202: // ECDSA_WITH_SHA512
				return CONTENT_DIGEST_CHUNKED_SHA512;
			case 0x0421: // VERITY_RSA_PKCS1_V1_5_WITH_SHA256
			case 0x0423: // VERITY_ECDSA_WITH_SHA256
			case 0x0425: // VERITY_DSA_WITH_SHA256
				return CONTENT_DIGEST_VERITY_CHUNKED_SHA256;
			default:
				return -1;
		}
	}

	// AOSP ApkSigningBlockUtils.compareContentDigestAlgorithm(): CHUNKED_SHA256 < VERITY_CHUNKED_SHA256 < CHUNKED_SHA512
	private static int contentDigestRank(int contentDigestAlgorithm) {
		switch (contentDigestAlgorithm) {
			case CONTENT_DIGEST_CHUNKED_SHA256:
				return 0;
			case CONTENT_DIGEST_VERITY_CHUNKED_SHA256:
				return 1;
			case CONTENT_DIGEST_CHUNKED_SHA512:
				return 2;
			default:
				return -1;
		}
	}

	/**
	 * The content digests of the v3 (else v2) signers, by content digest algorithm, like the contentDigests of
	 * AOSP's ApkSignatureVerifier: of each signer only the digest of its best supported signature algorithm
	 * (ApkSignatureSchemeV2Verifier/V3Verifier.verifySigner()); v3 signers for other SDK versions are skipped.
	 * As for the certificates, the signatures are not verified. Returns null if the APK has no v2/v3 signature.
	 */
	static java.util.Map<Integer, byte[]> readContentDigests(String apkPath) {
		try (RandomAccessFile apk = new RandomAccessFile(apkPath, "r")) {
			Location location = find(apk);
			ByteBuffer block = location != null ? findPair(location, ID_V3, ID_V3) : null;
			boolean v3 = block != null;
			if (block == null && location != null)
				block = findPair(location, ID_V2, ID_V2);
			if (block == null)
				return null;
			java.util.Map<Integer, byte[]> result = new java.util.HashMap<>();
			ByteBuffer signers = lengthPrefixed(block);
			while (signers.hasRemaining()) {
				ByteBuffer signer = lengthPrefixed(signers);
				ByteBuffer signedData = lengthPrefixed(signer);
				if (v3) {
					int minSdk = signer.getInt();
					int maxSdk = signer.getInt();
					if (android.os.Build.VERSION.SDK_INT < minSdk || android.os.Build.VERSION.SDK_INT > maxSdk)
						continue; // this signature isn't meant to be used with this platform
				}
				ByteBuffer signatures = lengthPrefixed(signer);
				int bestSigAlgorithm = -1;
				while (signatures.hasRemaining()) {
					int sigAlgorithm = lengthPrefixed(signatures).getInt();
					int rank = contentDigestRank(contentDigestAlgorithm(sigAlgorithm));
					if (rank != -1 && (bestSigAlgorithm == -1 || rank > contentDigestRank(contentDigestAlgorithm(bestSigAlgorithm))))
						bestSigAlgorithm = sigAlgorithm;
				}
				if (bestSigAlgorithm == -1)
					continue;
				ByteBuffer digests = lengthPrefixed(signedData);
				while (digests.hasRemaining()) {
					ByteBuffer digest = lengthPrefixed(digests);
					int sigAlgorithm = digest.getInt();
					ByteBuffer value = lengthPrefixed(digest);
					if (sigAlgorithm == bestSigAlgorithm) {
						byte[] bytes = new byte[value.remaining()];
						value.get(bytes);
						result.put(contentDigestAlgorithm(sigAlgorithm), bytes);
						break;
					}
				}
			}
			return result;
		} catch (Exception e) { // I/O errors or a malformed block
			Slog.w("ApkSigningBlock", "Unable to read APK signing block of " + apkPath, e);
		}
		return null;
	}

	/**
	 * AOSP ApkSigningBlockUtils.computeContentDigestsPer1MbChunk(): the v2/v3 content digest of the APK without
	 * its signing block, for CONTENT_DIGEST_CHUNKED_SHA256/SHA512.
	 */
	static byte[][] computeContentDigestsPer1MbChunk(int[] digestAlgorithms, RandomAccessFile apk, Location location)
	    throws java.io.IOException, java.security.DigestException {
		// For the purposes of integrity verification, ZIP End of Central Directory's field Start of
		// Central Directory must be considered to point to the offset of the APK Signing Block.
		byte[] eocd = location.eocd.clone();
		ByteBuffer.wrap(eocd).order(ByteOrder.LITTLE_ENDIAN).putInt(16, (int)location.signingBlockOffset);
		long[][] sections = {{0, location.signingBlockOffset},
		                     {location.centralDirOffset, location.eocdOffset - location.centralDirOffset}};
		final int chunkSize = 1024 * 1024;
		long chunkCount = (eocd.length + chunkSize - 1) / chunkSize;
		for (long[] section : sections)
			chunkCount += (section[1] + chunkSize - 1) / chunkSize;

		java.security.MessageDigest[] mds = new java.security.MessageDigest[digestAlgorithms.length];
		java.io.ByteArrayOutputStream[] chunkDigests = new java.io.ByteArrayOutputStream[digestAlgorithms.length];
		byte[] countPrefix = new byte[5];
		countPrefix[0] = 0x5a;
		ByteBuffer.wrap(countPrefix).order(ByteOrder.LITTLE_ENDIAN).putInt(1, (int)chunkCount);
		for (int i = 0; i < digestAlgorithms.length; i++) {
			try {
				mds[i] = java.security.MessageDigest.getInstance(digestAlgorithms[i] == CONTENT_DIGEST_CHUNKED_SHA512 ? "SHA-512" : "SHA-256");
			} catch (java.security.NoSuchAlgorithmException e) {
				throw new RuntimeException(e);
			}
			chunkDigests[i] = new java.io.ByteArrayOutputStream();
			chunkDigests[i].write(countPrefix, 0, countPrefix.length);
		}

		byte[] chunk = new byte[chunkSize];
		byte[] chunkPrefix = new byte[5];
		chunkPrefix[0] = (byte)0xa5;
		for (int s = 0; s <= sections.length; s++) {
			long offset = s < sections.length ? sections[s][0] : 0;
			long remaining = s < sections.length ? sections[s][1] : eocd.length;
			while (remaining > 0) {
				int size = (int)Math.min(remaining, chunkSize);
				if (s < sections.length) {
					apk.seek(offset);
					apk.readFully(chunk, 0, size);
				} else {
					System.arraycopy(eocd, (int)offset, chunk, 0, size);
				}
				ByteBuffer.wrap(chunkPrefix).order(ByteOrder.LITTLE_ENDIAN).putInt(1, size);
				for (int i = 0; i < mds.length; i++) {
					mds[i].update(chunkPrefix);
					mds[i].update(chunk, 0, size);
					byte[] digest = mds[i].digest();
					chunkDigests[i].write(digest, 0, digest.length);
				}
				offset += size;
				remaining -= size;
			}
		}

		byte[][] result = new byte[digestAlgorithms.length][];
		for (int i = 0; i < mds.length; i++)
			result[i] = mds[i].digest(chunkDigests[i].toByteArray());
		return result;
	}

	// signers { signer { signed data { digests, certificates, ... }, ... } }
	private static Signature[] readSigners(ByteBuffer block) {
		ArrayList<Signature> signatures = new ArrayList<>();
		ByteBuffer signers = lengthPrefixed(block);
		while (signers.hasRemaining()) {
			ByteBuffer signedData = lengthPrefixed(lengthPrefixed(signers));
			lengthPrefixed(signedData); // digests
			// the first certificate is the signer's own, the rest is its chain
			ByteBuffer certificate = lengthPrefixed(lengthPrefixed(signedData));
			byte[] bytes = new byte[certificate.remaining()];
			certificate.get(bytes);
			signatures.add(new Signature(bytes));
		}
		return signatures.isEmpty() ? null : signatures.toArray(new Signature[0]);
	}

	private static ByteBuffer lengthPrefixed(ByteBuffer buf) {
		return slice(buf, buf.getInt());
	}

	// returns the next `length` bytes of buf and skips them; throws if they aren't there
	private static ByteBuffer slice(ByteBuffer buf, int length) {
		ByteBuffer slice = buf.slice().order(ByteOrder.LITTLE_ENDIAN);
		slice.limit(length);
		buf.position(buf.position() + length);
		return slice;
	}
}
