package android.se.omapi;

import android.content.Context;
import java.util.concurrent.Executor;

/* AOSP SEService (android16-release, OMAPI). It binds to com.android.se.SecureElementService; ATL has no secure
 * element and no such service, so the binding never succeeds (AOSP bindService() is false): the listener is never
 * told, isConnected() stays false and the readers are not available ("service not connected to system"). */
public final class SEService {
	public static final int IO_ERROR = 1;
	public static final int NO_SUCH_ELEMENT_ERROR = 2;
	public static final String ACTION_SECURE_ELEMENT_STATE_CHANGED = "android.se.omapi.action.SECURE_ELEMENT_STATE_CHANGED";
	public static final String EXTRA_READER_NAME = "android.se.omapi.extra.READER_NAME";
	public static final String EXTRA_READER_STATE = "android.se.omapi.extra.READER_STATE";

	public interface OnConnectedListener {
		void onConnected();
	}

	public SEService(Context context, Executor executor, OnConnectedListener listener) {
		if (context == null || listener == null || executor == null)
			throw new NullPointerException("Arguments must not be null");
	}

	public boolean isConnected() {
		return false;
	}

	public Reader[] getReaders() {
		throw new IllegalStateException("service not connected to system");
	}

	public Reader getUiccReader(int slotNumber) {
		if (slotNumber < 1)
			throw new IllegalArgumentException("slotNumber should be larger than 0");
		throw new IllegalStateException("service not connected to system");
	}

	public void shutdown() {}

	public String getVersion() {
		return "3.3";
	}
}
