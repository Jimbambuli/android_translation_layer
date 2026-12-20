/*
 * Copyright (C) 2022 The Android Open Source Project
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

package android.companion.virtual;

import android.annotation.NonNull;
import android.annotation.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/* AOSP returns null from getSystemService(VirtualDeviceManager.class) without FEATURE_COMPANION_DEVICE_SETUP; with
 * no virtual device ever created, the manager would report none */
public final class VirtualDeviceManager {
    VirtualDeviceManager() {}

    @Nullable
    public VirtualDevice getVirtualDevice(int deviceId) {
        return null;
    }

    @NonNull
    public List<VirtualDevice> getVirtualDevices() {
        return Collections.emptyList();
    }

    public void registerVirtualDeviceListener(@NonNull Executor executor, @NonNull VirtualDeviceListener listener) {}

    public void unregisterVirtualDeviceListener(@NonNull VirtualDeviceListener listener) {}

    public interface VirtualDeviceListener {
        default void onVirtualDeviceCreated(int deviceId) {}

        default void onVirtualDeviceClosed(int deviceId) {}
    }
}
