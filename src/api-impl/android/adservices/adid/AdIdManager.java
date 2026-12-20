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

package android.adservices.adid;

import static android.adservices.common.AndroidRCommonUtil.invokeCallbackOnErrorOnRvc;

import android.adservices.common.AdServicesOutcomeReceiver;
import android.adservices.common.OutcomeReceiverConverter;
import android.annotation.CallbackExecutor;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.OutcomeReceiver;

import com.android.adservices.shared.common.exception.ServiceUnavailableException;

import java.util.Objects;
import java.util.concurrent.Executor;

/* AOSP AdIdManager on a device without the AdServices module: the service cannot be bound, so every call
 * reports ServiceUnavailableException through the callback */
public class AdIdManager {
    public static final String ADID_SERVICE = "adid_service";

    private final Context mContext;

    @NonNull
    public static AdIdManager get(@NonNull Context context) {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? context.getSystemService(AdIdManager.class)
                : new AdIdManager(context);
    }

    public AdIdManager(Context context) {
        mContext = context;
    }

    public void getAdId(
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<AdId, Exception> callback) {
        Objects.requireNonNull(executor, "executor must not be null");
        Objects.requireNonNull(callback, "callback must not be null");
        executor.execute(() -> callback.onError(new ServiceUnavailableException("Service is not available.")));
    }

    @Deprecated
    public void getAdId(
            @NonNull @CallbackExecutor Executor executor,
            @NonNull AdServicesOutcomeReceiver<AdId, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        getAdId(executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }
}
