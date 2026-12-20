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

package android.adservices.measurement;

import static android.adservices.common.AndroidRCommonUtil.invokeCallbackOnErrorOnRvc;

import android.adservices.common.AdServicesOutcomeReceiver;
import android.adservices.common.OutcomeReceiverConverter;
import android.annotation.CallbackExecutor;
import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.OutcomeReceiver;
import android.view.InputEvent;

import java.util.Objects;
import java.util.concurrent.Executor;

/* AOSP MeasurementManager without the AdServices module: getService() throws IllegalStateException, which the
 * registration calls pass to the callback through the executor; the API status is DISABLED */
public class MeasurementManager {
    public static final String MEASUREMENT_SERVICE = "measurement_service";

    public static final int MEASUREMENT_API_STATE_DISABLED = 0;

    public static final int MEASUREMENT_API_STATE_ENABLED = 1;

    @NonNull
    public static MeasurementManager get(@NonNull Context context) {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? context.getSystemService(MeasurementManager.class)
                : new MeasurementManager(context);
    }

    public MeasurementManager(Context context) {}

    private static void requireExecutorForCallback(Executor executor, OutcomeReceiver<Object, Exception> callback) {
        if (callback != null && executor == null) {
            throw new IllegalArgumentException("Executor should be provided when callback is provided.");
        }
    }

    private static void serviceNotFound(Executor executor, OutcomeReceiver<Object, Exception> callback) {
        requireExecutorForCallback(executor, callback);
        if (callback != null) {
            executor.execute(() -> callback.onError(new IllegalStateException("Unable to find the service")));
        }
    }

    public void registerSource(
            @NonNull Uri attributionSource,
            @Nullable InputEvent inputEvent,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(attributionSource);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void registerSource(
            @NonNull Uri attributionSource,
            @Nullable InputEvent inputEvent,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        registerSource(attributionSource, inputEvent, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void registerSource(
            @NonNull SourceRegistrationRequest request,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(request);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void registerSource(
            @NonNull SourceRegistrationRequest request,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        registerSource(request, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void registerWebSource(
            @NonNull WebSourceRegistrationRequest request,
            @Nullable Executor executor,
            @Nullable OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(request);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void registerWebSource(
            @NonNull WebSourceRegistrationRequest request,
            @Nullable Executor executor,
            @Nullable AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        registerWebSource(request, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void registerWebTrigger(
            @NonNull WebTriggerRegistrationRequest request,
            @Nullable Executor executor,
            @Nullable OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(request);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void registerWebTrigger(
            @NonNull WebTriggerRegistrationRequest request,
            @Nullable Executor executor,
            @Nullable AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        registerWebTrigger(request, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void registerTrigger(
            @NonNull Uri trigger,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(trigger);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void registerTrigger(
            @NonNull Uri trigger,
            @Nullable @CallbackExecutor Executor executor,
            @Nullable AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        registerTrigger(trigger, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void deleteRegistrations(
            @NonNull DeletionRequest deletionRequest,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> callback) {
        Objects.requireNonNull(deletionRequest);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(callback);
        serviceNotFound(executor, callback);
    }

    @Deprecated
    public void deleteRegistrations(
            @NonNull DeletionRequest deletionRequest,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull AdServicesOutcomeReceiver<Object, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        deleteRegistrations(deletionRequest, executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }

    public void getMeasurementApiStatus(
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Integer, Exception> callback) {
        Objects.requireNonNull(executor);
        Objects.requireNonNull(callback);
        executor.execute(() -> callback.onResult(MEASUREMENT_API_STATE_DISABLED));
    }

    @Deprecated
    public void getMeasurementApiStatus(
            @NonNull @CallbackExecutor Executor executor,
            @NonNull AdServicesOutcomeReceiver<Integer, Exception> callback) {
        if (invokeCallbackOnErrorOnRvc(callback)) {
            return;
        }
        getMeasurementApiStatus(executor, OutcomeReceiverConverter.toOutcomeReceiver(callback));
    }
}
