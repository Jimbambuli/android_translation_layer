/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.content.pm;

import static android.content.pm.Checksum.TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256;
import static android.content.pm.Checksum.TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512;
import static android.content.pm.Checksum.TYPE_WHOLE_MD5;
import static android.content.pm.Checksum.TYPE_WHOLE_MERKLE_ROOT_4K_SHA256;
import static android.content.pm.Checksum.TYPE_WHOLE_SHA1;
import static android.content.pm.Checksum.TYPE_WHOLE_SHA256;
import static android.content.pm.Checksum.TYPE_WHOLE_SHA512;

import android.util.ArrayMap;
import android.util.Pair;
import android.util.Slog;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.DigestException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The part of the system server's com.android.server.pm.ApkChecksums that PackageManager.requestChecksums()
 * reaches, run in the app's process: ATL has no package manager service.
 *
 * Left out, because nothing on ATL provides them: hashes the kernel keeps (fs-verity, IncFS, v4 signatures)
 * and installer-provided checksums (.digests files written by PackageInstaller sessions). The v2/v3 content
 * digests are read from the signing block without verifying its signatures, as ATL does for the certificates.
 */
final class ApkChecksums {
	static final String TAG = "ApkChecksums";

	static final String ALGO_MD5 = "MD5";
	static final String ALGO_SHA1 = "SHA1";
	static final String ALGO_SHA256 = "SHA256";
	static final String ALGO_SHA512 = "SHA512";

	/**
	 * Fetch or calculate checksums for the collection of files.
	 *
	 * @param filesToChecksum          split name, null for base and File to fetch checksums for
	 * @param optional                 mask to fetch readily available checksums
	 * @param required                 mask to forcefully calculate if not available
	 */
	static List<ApkChecksum> getChecksums(List<Pair<String, File>> filesToChecksum,
	                                      @Checksum.TypeMask int optional,
	                                      @Checksum.TypeMask int required) {
		List<ApkChecksum> allChecksums = new ArrayList<>();
		for (int i = 0, size = filesToChecksum.size(); i < size; ++i) {
			final String split = filesToChecksum.get(i).first;
			final File file = filesToChecksum.get(i).second;
			Map<Integer, ApkChecksum> checksums = new ArrayMap<>();

			try {
				getAvailableApkChecksums(split, file, optional | required, checksums);
			} catch (Throwable e) {
				Slog.e(TAG, "Preferred checksum calculation error", e);
			}
			try {
				getRequiredApkChecksums(split, file, required, checksums);
				allChecksums.addAll(checksums.values());
			} catch (Throwable e) {
				Slog.e(TAG, "Required checksum calculation error", e);
			}
		}
		return allChecksums;
	}

	/**
	 * Fetch readily available checksums - enforced by the v2/v3 signature.
	 */
	private static void getAvailableApkChecksums(String split, File file,
	                                             @Checksum.TypeMask int types,
	                                             Map<Integer, ApkChecksum> checksums) {
		if (!file.exists()) {
			return;
		}
		final String filePath = file.getAbsolutePath();

		// System enforced: v2/v3.
		if (isRequired(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256, types, checksums) || isRequired(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512, types, checksums)) {
			Map<Integer, ApkChecksum> v2v3checksums = extractHashFromV2V3Signature(split, filePath, types);
			if (v2v3checksums != null) {
				checksums.putAll(v2v3checksums);
			}
		}
	}

	/**
	 * Calculate checksums for the requested types if not readily available.
	 */
	private static void getRequiredApkChecksums(String split, File file,
	                                            @Checksum.TypeMask int types,
	                                            Map<Integer, ApkChecksum> checksums) {
		// Manually calculating required checksums if not readily available.
		if (isRequired(TYPE_WHOLE_MERKLE_ROOT_4K_SHA256, types, checksums)) {
			try {
				byte[] generatedRootHash = generateFsVerityRootHash(file);
				checksums.put(TYPE_WHOLE_MERKLE_ROOT_4K_SHA256,
				              new ApkChecksum(split, TYPE_WHOLE_MERKLE_ROOT_4K_SHA256,
				                              verityHashForFile(file, generatedRootHash)));
			} catch (IOException | NoSuchAlgorithmException e) {
				Slog.e(TAG, "Error calculating WHOLE_MERKLE_ROOT_4K_SHA256", e);
			}
		}

		calculateChecksumIfRequested(checksums, split, file, types, TYPE_WHOLE_MD5);
		calculateChecksumIfRequested(checksums, split, file, types, TYPE_WHOLE_SHA1);
		calculateChecksumIfRequested(checksums, split, file, types, TYPE_WHOLE_SHA256);
		calculateChecksumIfRequested(checksums, split, file, types, TYPE_WHOLE_SHA512);

		calculatePartialChecksumsIfRequested(checksums, split, file, types);
	}

	private static boolean isRequired(@Checksum.Type int type,
	                                  @Checksum.TypeMask int types, Map<Integer, ApkChecksum> checksums) {
		if ((types & type) == 0) {
			return false;
		}
		if (checksums.containsKey(type)) {
			return false;
		}
		return true;
	}

	/* AOSP VerityBuilder.generateFsVerityRootHash() without salt: the fs-verity Merkle tree over 4 KB blocks */
	private static byte[] generateFsVerityRootHash(File file) throws IOException, NoSuchAlgorithmException {
		final int blockSize = 4096;
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		byte[] block = new byte[blockSize];
		java.io.ByteArrayOutputStream level = new java.io.ByteArrayOutputStream();
		try (FileInputStream fis = new FileInputStream(file)) {
			int n;
			while ((n = readFully(fis, block)) > 0) {
				java.util.Arrays.fill(block, n, blockSize, (byte)0); // the last block is zero-padded
				level.write(md.digest(block));
			}
		}
		byte[] hashes = level.toByteArray();
		// each level is digested in 4 KB blocks, until it fits into one block
		while (hashes.length > blockSize) {
			level.reset();
			for (int offset = 0; offset < hashes.length; offset += blockSize) {
				java.util.Arrays.fill(block, (byte)0);
				System.arraycopy(hashes, offset, block, 0, Math.min(blockSize, hashes.length - offset));
				level.write(md.digest(block));
			}
			hashes = level.toByteArray();
		}
		// the root hash is the digest of the first block (i.e. first level)
		return md.digest(java.util.Arrays.copyOf(hashes, blockSize));
	}

	private static int readFully(FileInputStream fis, byte[] block) throws IOException {
		int n = 0;
		int read;
		while (n < block.length && (read = fis.read(block, n, block.length - n)) != -1)
			n += read;
		return n;
	}

	/**
	 * Returns fs-verity digest as described in
	 * https://www.kernel.org/doc/html/latest/filesystems/fsverity.html#fs-verity-descriptor
	 * @param file the Merkle tree is built over
	 * @param rootHash Merkle tree root hash
	 */
	static byte[] verityHashForFile(File file, byte[] rootHash) {
		try {
			ByteBuffer buffer = ByteBuffer.allocate(256); // sizeof(fsverity_descriptor)
			buffer.order(ByteOrder.LITTLE_ENDIAN);
			buffer.put((byte)1);              // __u8 version, must be 1
			buffer.put((byte)1);              // __u8 hash_algorithm, FS_VERITY_HASH_ALG_SHA256
			buffer.put((byte)12);             // __u8, FS_VERITY_LOG_BLOCKSIZE
			buffer.put((byte)0);              // __u8, size of salt in bytes; 0 if none
			buffer.putInt(0);                 // __le32 __reserved_0x04, must be 0
			buffer.putLong(file.length());    // __le64 data_size
			buffer.put(rootHash);             // root_hash, first 32 bytes
			final int padding = 32 + 32 + 144; // root_hash, last 32 bytes, we are using sha256.
			// salt, 32 bytes
			// reserved, 144 bytes
			for (int i = 0; i < padding; ++i) {
				buffer.put((byte)0);
			}

			buffer.flip();

			final MessageDigest md = MessageDigest.getInstance(ALGO_SHA256);
			md.update(buffer);
			return md.digest();
		} catch (NoSuchAlgorithmException e) {
			Slog.e(TAG, "Device does not support MessageDigest algorithm", e);
			return null;
		}
	}

	private static Map<Integer, ApkChecksum> extractHashFromV2V3Signature(
	    String split, String filePath, int types) {
		Map<Integer, byte[]> contentDigests = ApkSigningBlock.readContentDigests(filePath);
		if (contentDigests == null) {
			return null;
		}

		Map<Integer, ApkChecksum> checksums = new ArrayMap<>();
		if ((types & TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256) != 0) {
			byte[] hash = contentDigests.getOrDefault(ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA256, null);
			if (hash != null) {
				checksums.put(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256,
				              new ApkChecksum(split, TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256, hash));
			}
		}
		if ((types & TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512) != 0) {
			byte[] hash = contentDigests.getOrDefault(ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA512, null);
			if (hash != null) {
				checksums.put(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512,
				              new ApkChecksum(split, TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512, hash));
			}
		}
		return checksums;
	}

	private static String getMessageDigestAlgoForChecksumKind(int type)
	    throws NoSuchAlgorithmException {
		switch (type) {
			case TYPE_WHOLE_MD5:
				return ALGO_MD5;
			case TYPE_WHOLE_SHA1:
				return ALGO_SHA1;
			case TYPE_WHOLE_SHA256:
				return ALGO_SHA256;
			case TYPE_WHOLE_SHA512:
				return ALGO_SHA512;
			default:
				throw new NoSuchAlgorithmException("Invalid checksum type: " + type);
		}
	}

	private static void calculateChecksumIfRequested(Map<Integer, ApkChecksum> checksums,
	                                                 String split, File file, int required, int type) {
		if ((required & type) != 0 && !checksums.containsKey(type)) {
			final byte[] checksum = getApkChecksum(file, type);
			if (checksum != null) {
				checksums.put(type, new ApkChecksum(split, type, checksum));
			}
		}
	}

	static final int MIN_BUFFER_SIZE = 4 * 1024;
	static final int MAX_BUFFER_SIZE = 128 * 1024;

	private static byte[] getApkChecksum(File file, int type) {
		final int bufferSize = (int)Math.max(MIN_BUFFER_SIZE,
		                                     Math.min(MAX_BUFFER_SIZE, file.length()));
		try (FileInputStream fis = new FileInputStream(file)) {
			final byte[] buffer = new byte[bufferSize];
			int nread = 0;

			final String algo = getMessageDigestAlgoForChecksumKind(type);
			MessageDigest md = MessageDigest.getInstance(algo);
			while ((nread = fis.read(buffer)) != -1) {
				md.update(buffer, 0, nread);
			}

			return md.digest();
		} catch (IOException e) {
			Slog.e(TAG, "Error reading " + file.getAbsolutePath() + " to compute hash.", e);
			return null;
		} catch (NoSuchAlgorithmException e) {
			Slog.e(TAG, "Device does not support MessageDigest algorithm", e);
			return null;
		}
	}

	private static int[] getContentDigestAlgos(boolean needSignatureSha256,
	                                           boolean needSignatureSha512) {
		if (needSignatureSha256 && needSignatureSha512) {
			// Signature block present, but no digests???
			return new int[] {ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA256, ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA512};
		} else if (needSignatureSha256) {
			return new int[] {ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA256};
		} else {
			return new int[] {ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA512};
		}
	}

	private static int getChecksumKindForContentDigestAlgo(int contentDigestAlgo) {
		switch (contentDigestAlgo) {
			case ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA256:
				return TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256;
			case ApkSigningBlock.CONTENT_DIGEST_CHUNKED_SHA512:
				return TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512;
			default:
				return -1;
		}
	}

	private static void calculatePartialChecksumsIfRequested(Map<Integer, ApkChecksum> checksums,
	                                                         String split, File file, int required) {
		boolean needSignatureSha256 =
		    (required & TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256) != 0 && !checksums.containsKey(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA256);
		boolean needSignatureSha512 =
		    (required & TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512) != 0 && !checksums.containsKey(TYPE_PARTIAL_MERKLE_ROOT_1M_SHA512);
		if (!needSignatureSha256 && !needSignatureSha512) {
			return;
		}

		try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
			ApkSigningBlock.Location signatureInfo = ApkSigningBlock.find(raf);
			if (signatureInfo == null) {
				Slog.e(TAG, "V2/V3 signatures not found in " + file.getAbsolutePath());
				return;
			}

			final int[] digestAlgos = getContentDigestAlgos(needSignatureSha256, needSignatureSha512);
			byte[][] digests = ApkSigningBlock.computeContentDigestsPer1MbChunk(digestAlgos, raf, signatureInfo);
			for (int i = 0, size = digestAlgos.length; i < size; ++i) {
				int checksumKind = getChecksumKindForContentDigestAlgo(digestAlgos[i]);
				if (checksumKind != -1) {
					checksums.put(checksumKind, new ApkChecksum(split, checksumKind, digests[i]));
				}
			}
		} catch (IOException | DigestException e) {
			Slog.e(TAG, "Error computing hash.", e);
		}
	}
}
