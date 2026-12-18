/*
 * Copyright (C) 2021 The Android Open Source Project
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

package android.app;

import android.annotation.IntDef;
import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The GameManager allows system apps to modify and query the game mode of apps.
 *
 * ATL: AOSP's GameManager with a null mService, the path AOSP takes when the game manager service is not
 * published (GameManagerService). There is no game mode, so every app gets {@link #GAME_MODE_UNSUPPORTED},
 * game states and mode changes go nowhere. The @SystemApi members that need GameModeInfo/GameModeConfiguration
 * (getGameModeInfo(), updateCustomGameModeConfiguration()) are not part of ATL.
 */
public final class GameManager {

    private static final String TAG = "GameManager";

    private final @Nullable Context mContext;

    /** @hide */
    @IntDef(flag = false, prefix = {"GAME_MODE_"}, value = {
            GAME_MODE_UNSUPPORTED, // 0
            GAME_MODE_STANDARD, // 1
            GAME_MODE_PERFORMANCE, // 2
            GAME_MODE_BATTERY, // 3
            GAME_MODE_CUSTOM, // 4
    })
    @Retention(RetentionPolicy.SOURCE)
    public @interface GameMode {
    }

    /**
     * Game mode is not supported for this application.
     */
    public static final int GAME_MODE_UNSUPPORTED = 0;

    /**
     * Standard game mode means the platform will use the game's default
     * performance characteristics.
     */
    public static final int GAME_MODE_STANDARD = 1;

    /**
     * Performance game mode maximizes the game's performance.
     * <p>
     * This game mode is highly likely to increase battery consumption.
     */
    public static final int GAME_MODE_PERFORMANCE = 2;

    /**
     * Battery game mode will save battery and give longer game play time.
     */
    public static final int GAME_MODE_BATTERY = 3;

    /**
     * Custom game mode that has user-provided configuration overrides.
     */
    public static final int GAME_MODE_CUSTOM = 4;

    GameManager(Context context) {
        mContext = context;
    }

    /**
     * Return the user selected game mode for this application.
     * <p>
     * An application can use <code>android:isGame="true"</code> or
     * <code>android:appCategory="game"</code> to indicate that the application is a game. If an
     * application is not a game, always return {@link #GAME_MODE_UNSUPPORTED}.
     */
    public @GameMode int getGameMode() {
        return getGameModeImpl(mContext.getPackageName(),
                mContext.getApplicationInfo().targetSdkVersion);
    }

    /**
     * Gets the game mode for the given package.
     * @hide
     */
    public @GameMode int getGameMode(@NonNull String packageName) {
        final int targetSdkVersion;
        try {
            final ApplicationInfo applicationInfo = mContext.getPackageManager().getApplicationInfo(
                    packageName, PackageManager.ApplicationInfoFlags.of(0));
            targetSdkVersion = applicationInfo.targetSdkVersion;
        } catch (PackageManager.NameNotFoundException ex) {
            return GAME_MODE_UNSUPPORTED;
        }
        return getGameModeImpl(packageName, targetSdkVersion);
    }

    /* AOSP: if (mService == null) return GAME_MODE_UNSUPPORTED */
    private @GameMode int getGameModeImpl(@NonNull String packageName, int targetSdkVersion) {
        return GAME_MODE_UNSUPPORTED;
    }

    /**
     * Sets the game mode for the given package (AOSP without the service: nothing).
     * @hide
     */
    public void setGameMode(@NonNull String packageName, @GameMode int gameMode) {
    }

    /**
     * Returns a list of supported game modes for a given package (AOSP without the service: none).
     * @hide
     */
    public @GameMode int[] getAvailableGameModes(@NonNull String packageName) {
        return new int[0];
    }

    /**
     * Returns if ANGLE is enabled for a given package and user ID (AOSP without the service: false).
     * @hide
     */
    public boolean isAngleEnabled(@NonNull String packageName) {
        return false;
    }

    /**
     * Set up the automatic power boost if appropriate (AOSP without the service: nothing).
     * @hide
     */
    public void notifyGraphicsEnvironmentSetup() {
    }

    /**
     * Called by games to communicate the current state to the platform (AOSP without the service:
     * the state goes nowhere).
     * @param gameState An object set to the current state.
     */
    public void setGameState(@NonNull GameState gameState) {
    }

    /**
     * Sets the game service provider to the given package name for test only (AOSP without the
     * service: nothing).
     * @hide
     */
    public void setGameServiceProvider(@Nullable String packageName) {
    }
}
