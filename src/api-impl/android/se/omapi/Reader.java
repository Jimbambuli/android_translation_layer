package android.se.omapi;

/* AOSP Reader (android16-release, OMAPI): a secure element slot. SEService hands out none in ATL (no secure element
 * service), so no Reader is ever created; only the members that do not need a Session are here. */
public final class Reader {
	private final String mName;
	private final SEService mService;

	Reader(SEService service, String name) {
		mService = service;
		mName = name;
	}

	public String getName() {
		return mName;
	}

	public boolean isSecureElementPresent() {
		return false;
	}

	public SEService getSEService() {
		return mService;
	}

	public void closeSessions() {}
}
