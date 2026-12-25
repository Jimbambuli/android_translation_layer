package android.security.keystore;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.Key;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.KeyStoreSpi;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * KeyStore.getInstance("AndroidCAStore"): the certificates the system trusts (AOSP: the files of /system/etc/security/cacerts
 * and the user's). ATL's are the trust store the process was started with (-Djavax.net.ssl.trustStore, which
 * APK Starter sets) or the system's Java store: a Java key store, or the PEM bundle of the distribution's CA
 * certificates (/etc/ssl/certs/ca-certificates.crt and the like). It is read-only, as AOSP's is for apps.
 */
public class AndroidCAStore extends KeyStoreSpi {
	/* the trust store of this process, read once: every KeyStore.getInstance("AndroidCAStore") shows the same certificates */
	private static final class Table {
		final String path;
		final Date date;
		final Map<String, Certificate> certs;
		Table(String path, Date date, Map<String, Certificate> certs) { this.path = path; this.date = date; this.certs = certs; }
	}
	private static Table table;

	private static synchronized Table table() {
		String path = System.getProperty("javax.net.ssl.trustStore", "/etc/ssl/certs/java/cacerts");
		if (table == null || !table.path.equals(path)) {
			try {
				table = load(path);
			} catch (Exception e) {
				throw new IllegalStateException("system trust store: " + e, e);
			}
		}
		return table;
	}

	private static Table load(String path) throws IOException, java.security.GeneralSecurityException {
		File file = new File(path);
		Map<String, Certificate> certs = new LinkedHashMap<>();
		if (isPem(file)) {
			pemCertificates(file, certs);
		} else {
			String password = System.getProperty("javax.net.ssl.trustStorePassword", "changeit");
			/* the Java store of Debian is PKCS12, older ones are JKS */
			KeyStore ks = null;
			for (String type : new String[] {"PKCS12", "JKS"}) {
				try (InputStream in = file.exists() ? new FileInputStream(file) : null) {
					KeyStore candidate = KeyStore.getInstance(type);
					candidate.load(in, in != null ? password.toCharArray() : null);
					ks = candidate;
					break;
				} catch (IOException | java.security.GeneralSecurityException e) {
					if (type.equals("JKS")) {
						pemCertificates(file, certs);
						if (certs.isEmpty())
							throw e;
					}
				}
			}
			if (ks != null) {
				for (Enumeration<String> aliases = ks.aliases(); aliases.hasMoreElements();) {
					String alias = aliases.nextElement();
					if (ks.isCertificateEntry(alias))
						certs.put(alias, ks.getCertificate(alias));
				}
			}
		}
		return new Table(path, new Date(file.lastModified()), Collections.unmodifiableMap(certs));
	}

	/* a PEM bundle starts with (comments and) "-----BEGIN"; a Java store is binary, so it is not tried as one */
	private static boolean isPem(File file) {
		try (InputStream in = new FileInputStream(file)) {
			byte[] head = new byte[8192];
			int n = in.read(head);
			return n > 0 && new String(head, 0, n, java.nio.charset.StandardCharsets.ISO_8859_1).contains("-----BEGIN ");
		} catch (IOException e) {
			return false;
		}
	}

	/* the certificates of a PEM bundle into CERTS, named as AOSP's store names them ("system:...") */
	private static void pemCertificates(File file, Map<String, Certificate> certs) throws IOException, java.security.GeneralSecurityException {
		try (InputStream in = new FileInputStream(file)) {
			int n = 0;
			for (Certificate cert : java.security.cert.CertificateFactory.getInstance("X.509").generateCertificates(in))
				certs.put("system:" + n++, cert);
		}
	}

	@Override public Key engineGetKey(String alias, char[] password) throws NoSuchAlgorithmException, UnrecoverableKeyException { return null; }
	@Override public Certificate[] engineGetCertificateChain(String alias) { return null; }
	@Override public Certificate engineGetCertificate(String alias) { return table().certs.get(alias); }
	@Override public Date engineGetCreationDate(String alias) {
		Table t = table();
		return t.certs.containsKey(alias) ? t.date : null;
	}
	@Override public void engineSetKeyEntry(String alias, Key key, char[] password, Certificate[] chain) throws KeyStoreException {
		throw new KeyStoreException("the system trust store is read-only");
	}
	@Override public void engineSetKeyEntry(String alias, byte[] key, Certificate[] chain) throws KeyStoreException {
		throw new KeyStoreException("the system trust store is read-only");
	}
	@Override public void engineSetCertificateEntry(String alias, Certificate cert) throws KeyStoreException {
		throw new KeyStoreException("the system trust store is read-only");
	}
	@Override public void engineDeleteEntry(String alias) throws KeyStoreException {
		throw new KeyStoreException("the system trust store is read-only");
	}
	@Override public Enumeration<String> engineAliases() { return Collections.enumeration(table().certs.keySet()); }
	@Override public boolean engineContainsAlias(String alias) { return table().certs.containsKey(alias); }
	@Override public int engineSize() { return table().certs.size(); }
	@Override public boolean engineIsKeyEntry(String alias) { return false; }
	@Override public boolean engineIsCertificateEntry(String alias) { return engineContainsAlias(alias); }
	@Override public String engineGetCertificateAlias(Certificate cert) {
		for (Map.Entry<String, Certificate> e : table().certs.entrySet())
			if (e.getValue().equals(cert))
				return e.getKey();
		return null;
	}
	@Override public void engineStore(OutputStream stream, char[] password) throws IOException, NoSuchAlgorithmException, CertificateException {
		throw new UnsupportedOperationException("the system trust store is read-only");
	}
	@Override public void engineLoad(InputStream stream, char[] password) throws IOException, NoSuchAlgorithmException, CertificateException {
		// AOSP's AndroidCAStore ignores the arguments: it always shows the system's certificates
	}
}
