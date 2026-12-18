package android.content.res;

/**
 * One of the paths an AssetManager loads (AOSP ApkAssets). ATL keeps the native ApkAssets in
 * load_apk_assets()' cache and never frees them, so this holds only the path.
 * {@hide}
 */
public final class ApkAssets {
	private final String mAssetPath;

	ApkAssets(String assetPath) {
		mAssetPath = assetPath;
	}

	public String getAssetPath() {
		return mAssetPath;
	}

	/** {@hide} */
	public String getDebugName() {
		return mAssetPath;
	}

	@Override
	public String toString() {
		return "ApkAssets{path=" + getDebugName() + "}";
	}
}
