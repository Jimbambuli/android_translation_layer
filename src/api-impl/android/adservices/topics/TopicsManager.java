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

package android.adservices.topics;

import android.annotation.CallbackExecutor;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.OutcomeReceiver;

import com.android.adservices.shared.common.exception.ServiceUnavailableException;

import java.util.Objects;
import java.util.concurrent.Executor;

/* AOSP TopicsManager without the AdServices module: getService() throws ServiceUnavailableException */
public final class TopicsManager {
    public static final String TOPICS_SERVICE = "topics_service";

    /* When an app calls the Topics API directly, it sets the SDK name to empty string. */
    static final String EMPTY_SDK = "";

    /* Record observations by default. */
    static final boolean RECORD_OBSERVATION_DEFAULT = true;

    @NonNull
    public static TopicsManager get(@NonNull Context context) {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? context.getSystemService(TopicsManager.class)
                : new TopicsManager(context);
    }

    public TopicsManager(Context context) {}

    public void getTopics(
            @NonNull GetTopicsRequest getTopicsRequest,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<GetTopicsResponse, Exception> callback) {
        Objects.requireNonNull(getTopicsRequest);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(callback);
        throw new ServiceUnavailableException("Service is not available.");
    }
}
