package android.appwidget;

import android.app.Activity;
import android.content.Context;
import android.content.IntentSender;
import android.os.Bundle;
import android.util.SparseArray;
import android.widget.RemoteViews;

/* AOSP AppWidgetHost (android16-release) on a device without android.software.app_widgets: ATL has no widget
 * service (PackageManager.hasSystemFeature(FEATURE_APP_WIDGETS) is false, see AppWidgetManager), so every call takes
 * AOSP's sService == null path. Without the InteractionHandler constructor (hidden API, ATL has no
 * RemoteViews.InteractionHandler). */
public class AppWidgetHost {
	static final String TAG = "AppWidgetHost";

	private final int mHostId;
	private final SparseArray<AppWidgetHostListener> mListeners = new SparseArray<>();

	public AppWidgetHost(Context context, int hostId) {
		mHostId = hostId;
	}

	public void startListening() {}

	public void stopListening() {}

	/* AOSP: -1 without the service */
	public int allocateAppWidgetId() {
		return -1;
	}

	public final IntentSender getIntentSenderForConfigureActivity(int appWidgetId, int intentFlags) {
		return null;
	}

	public final void startAppWidgetConfigureActivityForResult(Activity activity, int appWidgetId, int intentFlags,
	                                                           int requestCode, Bundle options) {}

	public void setAppWidgetHidden() {}

	public int[] getAppWidgetIds() {
		return new int[0];
	}

	public void deleteAppWidgetId(int appWidgetId) {}

	public void deleteHost() {}

	public static void deleteAllHosts() {}

	/* AOSP: null without the service */
	public final AppWidgetHostView createView(Context context, int appWidgetId, AppWidgetProviderInfo appWidget) {
		return null;
	}

	protected AppWidgetHostView onCreateView(Context context, int appWidgetId, AppWidgetProviderInfo appWidget) {
		return new AppWidgetHostView(context);
	}

	/* AOSP first converts the provider's sizes to this display (AppWidgetProviderInfo.updateDimensions(), not in
	 * ATL); without the service nothing calls it */
	protected void onProviderChanged(int appWidgetId, AppWidgetProviderInfo appWidget) {
		AppWidgetHostListener v;
		synchronized (mListeners) {
			v = mListeners.get(appWidgetId);
		}
		if (v != null)
			v.onUpdateProviderInfo(appWidget);
	}

	public interface AppWidgetHostListener {
		void onUpdateProviderInfo(AppWidgetProviderInfo appWidget);

		void updateAppWidget(RemoteViews views);

		/* AOSP asks the service for the latest views; there is none */
		default void updateAppWidgetDeferred(String packageName, int appWidgetId) {
			updateAppWidget(null);
		}

		void onViewDataChanged(int viewId);
	}

	public void onAppWidgetRemoved(int appWidgetId) {}

	protected void onProvidersChanged() {}

	/* AOSP then asks the service for the widget's views (getAppWidgetViews); no service knows the widget: none */
	public void setListener(int appWidgetId, AppWidgetHostListener listener) {
		synchronized (mListeners) {
			mListeners.put(appWidgetId, listener);
		}
		listener.updateAppWidget(null);
	}

	public void removeListener(int appWidgetId) {
		synchronized (mListeners) {
			mListeners.remove(appWidgetId);
		}
	}

	protected void clearViews() {
		synchronized (mListeners) {
			mListeners.clear();
		}
	}
}
