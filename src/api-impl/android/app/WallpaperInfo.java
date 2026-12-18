package android.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.res.Resources;
import android.content.res.Resources.NotFoundException;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.service.wallpaper.WallpaperService;
import android.util.AttributeSet;
import android.util.Printer;
import android.util.Xml;
import java.io.IOException;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

/* AOSP WallpaperInfo (android16-release): the meta-data of a live wallpaper service. ATL has no wallpaper service
 * (WallpaperManager.getWallpaperInfo() is null, as in AOSP's DisabledWallpaperManager); apps build it themselves
 * from a ResolveInfo of their own or a parcel. */
public final class WallpaperInfo implements Parcelable {
	static final String TAG = "WallpaperInfo";

	final ResolveInfo mService;
	final String mSettingsActivityName;
	final int mThumbnailResource;
	final int mAuthorResource;
	final int mDescriptionResource;
	final int mContextUriResource;
	final int mContextDescriptionResource;
	final boolean mShowMetadataInPreview;
	final boolean mSupportsAmbientMode;
	final boolean mShouldUseDefaultUnfoldTransition;
	final String mSettingsSliceUri;
	final boolean mSupportMultipleDisplays;

	public WallpaperInfo(Context context, ResolveInfo service) throws XmlPullParserException, IOException {
		mService = service;
		ServiceInfo si = service.serviceInfo;
		final PackageManager pm = context.getPackageManager();
		XmlResourceParser parser;
		try {
			parser = si.loadXmlMetaData(pm, WallpaperService.SERVICE_META_DATA);
		} catch (Exception e) {	/* ATL's loadXmlMetaData() declares Exception; AOSP returns null for a missing resource */
			parser = null;
		}
		if (parser == null)
			throw new XmlPullParserException("No " + WallpaperService.SERVICE_META_DATA + " meta-data");
		try {
			Resources res = pm.getResourcesForApplication(si.applicationInfo);
			AttributeSet attrs = Xml.asAttributeSet(parser);
			int type;
			while ((type = parser.next()) != XmlPullParser.END_DOCUMENT && type != XmlPullParser.START_TAG) {
			}
			if (!"wallpaper".equals(parser.getName()))
				throw new XmlPullParserException("Meta-data does not start with wallpaper tag");
			TypedArray sa = res.obtainAttributes(attrs, com.android.internal.R.styleable.Wallpaper);
			mSettingsActivityName = sa.getString(com.android.internal.R.styleable.Wallpaper_settingsActivity);
			mThumbnailResource = sa.getResourceId(com.android.internal.R.styleable.Wallpaper_thumbnail, -1);
			mAuthorResource = sa.getResourceId(com.android.internal.R.styleable.Wallpaper_author, -1);
			mDescriptionResource = sa.getResourceId(com.android.internal.R.styleable.Wallpaper_description, -1);
			mContextUriResource = sa.getResourceId(com.android.internal.R.styleable.Wallpaper_contextUri, -1);
			mContextDescriptionResource = sa.getResourceId(com.android.internal.R.styleable.Wallpaper_contextDescription, -1);
			mShowMetadataInPreview = sa.getBoolean(com.android.internal.R.styleable.Wallpaper_showMetadataInPreview, false);
			/* watch wallpapers support ambient mode by default */
			mSupportsAmbientMode = sa.getBoolean(com.android.internal.R.styleable.Wallpaper_supportsAmbientMode,
			                                     pm.hasSystemFeature(PackageManager.FEATURE_WATCH));
			mShouldUseDefaultUnfoldTransition = sa.getBoolean(com.android.internal.R.styleable.Wallpaper_shouldUseDefaultUnfoldTransition, true);
			mSettingsSliceUri = sa.getString(com.android.internal.R.styleable.Wallpaper_settingsSliceUri);
			mSupportMultipleDisplays = sa.getBoolean(com.android.internal.R.styleable.Wallpaper_supportsMultipleDisplays, false);
			sa.recycle();
		} catch (PackageManager.NameNotFoundException e) {
			throw new XmlPullParserException("Unable to create context for: " + si.packageName);
		} finally {
			parser.close();
		}
	}

	WallpaperInfo(Parcel source) {
		mSettingsActivityName = source.readString();
		mThumbnailResource = source.readInt();
		mAuthorResource = source.readInt();
		mDescriptionResource = source.readInt();
		mContextUriResource = source.readInt();
		mContextDescriptionResource = source.readInt();
		mShowMetadataInPreview = source.readInt() != 0;
		mSupportsAmbientMode = source.readInt() != 0;
		mSettingsSliceUri = source.readString();
		mSupportMultipleDisplays = source.readInt() != 0;
		mShouldUseDefaultUnfoldTransition = source.readInt() != 0;
		mService = ResolveInfo.CREATOR.createFromParcel(source);
	}

	public String getPackageName() {
		return mService.serviceInfo.packageName;
	}

	public String getServiceName() {
		return mService.serviceInfo.name;
	}

	public ServiceInfo getServiceInfo() {
		return mService.serviceInfo;
	}

	public ComponentName getComponent() {
		return new ComponentName(mService.serviceInfo.packageName, mService.serviceInfo.name);
	}

	public CharSequence loadLabel(PackageManager pm) {
		return mService.loadLabel(pm);
	}

	public Drawable loadIcon(PackageManager pm) {
		return mService.loadIcon(pm);
	}

	public Drawable loadThumbnail(PackageManager pm) {
		if (mThumbnailResource < 0)
			return null;
		return pm.getDrawable(mService.serviceInfo.packageName, mThumbnailResource, mService.serviceInfo.applicationInfo);
	}

	public CharSequence loadAuthor(PackageManager pm) throws NotFoundException {
		if (mAuthorResource <= 0)
			throw new NotFoundException();
		String packageName = mService.resolvePackageName;
		ApplicationInfo applicationInfo = null;
		if (packageName == null) {
			packageName = mService.serviceInfo.packageName;
			applicationInfo = mService.serviceInfo.applicationInfo;
		}
		return pm.getText(packageName, mAuthorResource, applicationInfo);
	}

	public CharSequence loadDescription(PackageManager pm) throws NotFoundException {
		String packageName = mService.resolvePackageName;
		ApplicationInfo applicationInfo = null;
		if (packageName == null) {
			packageName = mService.serviceInfo.packageName;
			applicationInfo = mService.serviceInfo.applicationInfo;
		}
		if (mService.serviceInfo.descriptionRes != 0)
			return pm.getText(packageName, mService.serviceInfo.descriptionRes, applicationInfo);
		if (mDescriptionResource <= 0)
			throw new NotFoundException();
		return pm.getText(packageName, mDescriptionResource, mService.serviceInfo.applicationInfo);
	}

	public Uri loadContextUri(PackageManager pm) throws NotFoundException {
		if (mContextUriResource <= 0)
			throw new NotFoundException();
		String packageName = mService.resolvePackageName;
		ApplicationInfo applicationInfo = null;
		if (packageName == null) {
			packageName = mService.serviceInfo.packageName;
			applicationInfo = mService.serviceInfo.applicationInfo;
		}
		CharSequence contextUri = pm.getText(packageName, mContextUriResource, applicationInfo);
		if (contextUri == null)
			return null;
		return Uri.parse(contextUri.toString());
	}

	public CharSequence loadContextDescription(PackageManager pm) throws NotFoundException {
		if (mContextDescriptionResource <= 0)
			throw new NotFoundException();
		String packageName = mService.resolvePackageName;
		ApplicationInfo applicationInfo = null;
		if (packageName == null) {
			packageName = mService.serviceInfo.packageName;
			applicationInfo = mService.serviceInfo.applicationInfo;
		}
		return pm.getText(packageName, mContextDescriptionResource, applicationInfo).toString();
	}

	public boolean getShowMetadataInPreview() {
		return mShowMetadataInPreview;
	}

	public boolean supportsAmbientMode() {
		return mSupportsAmbientMode;
	}

	public String getSettingsActivity() {
		return mSettingsActivityName;
	}

	public Uri getSettingsSliceUri() {
		if (mSettingsSliceUri == null)
			return null;
		return Uri.parse(mSettingsSliceUri);
	}

	public boolean supportsMultipleDisplays() {
		return mSupportMultipleDisplays;
	}

	public boolean shouldUseDefaultUnfoldTransition() {
		return mShouldUseDefaultUnfoldTransition;
	}

	/* AOSP also dumps mService (ResolveInfo.dump(), not in ATL); here its component */
	public void dump(Printer pw, String prefix) {
		pw.println(prefix + "Service:");
		pw.println(prefix + "  " + getComponent().flattenToShortString());
		pw.println(prefix + "mSettingsActivityName=" + mSettingsActivityName);
	}

	@Override
	public String toString() {
		return "WallpaperInfo{" + mService.serviceInfo.name + ", settings: " + mSettingsActivityName + "}";
	}

	public void writeToParcel(Parcel dest, int flags) {
		dest.writeString(mSettingsActivityName);
		dest.writeInt(mThumbnailResource);
		dest.writeInt(mAuthorResource);
		dest.writeInt(mDescriptionResource);
		dest.writeInt(mContextUriResource);
		dest.writeInt(mContextDescriptionResource);
		dest.writeInt(mShowMetadataInPreview ? 1 : 0);
		dest.writeInt(mSupportsAmbientMode ? 1 : 0);
		dest.writeString(mSettingsSliceUri);
		dest.writeInt(mSupportMultipleDisplays ? 1 : 0);
		dest.writeInt(mShouldUseDefaultUnfoldTransition ? 1 : 0);
		mService.writeToParcel(dest, flags);
	}

	public static final Parcelable.Creator<WallpaperInfo> CREATOR = new Parcelable.Creator<WallpaperInfo>() {
		public WallpaperInfo createFromParcel(Parcel source) {
			return new WallpaperInfo(source);
		}

		public WallpaperInfo[] newArray(int size) {
			return new WallpaperInfo[size];
		}
	};

	public int describeContents() {
		return 0;
	}
}
