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

package android.adservices.signals;

import android.annotation.CallbackExecutor;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.OutcomeReceiver;

import java.util.Objects;
import java.util.concurrent.Executor;

/* AOSP ProtectedSignalsManager without the AdServices module: getService() throws IllegalStateException */
public class ProtectedSignalsManager {
    public static final String PROTECTED_SIGNALS_SERVICE = "protected_signals_service";

    @NonNull
    public static ProtectedSignalsManager get(@NonNull Context context) {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? context.getSystemService(ProtectedSignalsManager.class)
                : new ProtectedSignalsManager(context);
    }

    public ProtectedSignalsManager(Context context) {}

    public void updateSignals(
            @NonNull UpdateSignalsRequest updateSignalsRequest,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> receiver) {
        Objects.requireNonNull(updateSignalsRequest);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        throw new IllegalStateException("Unable to find the service");
    }
}
