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

package android.adservices.adselection;

import android.annotation.CallbackExecutor;
import android.annotation.NonNull;
import android.content.Context;
import android.os.Build;
import android.os.OutcomeReceiver;

import java.util.Objects;
import java.util.concurrent.Executor;

/* AOSP AdSelectionManager without the AdServices module: the service is null, AOSP catches the
 * NullPointerException and passes an IllegalStateException to the receiver (on the calling thread) */
public class AdSelectionManager {
    public static final String AD_SELECTION_SERVICE = "ad_selection_service";

    @NonNull
    public static AdSelectionManager get(@NonNull Context context) {
        return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? context.getSystemService(AdSelectionManager.class)
                : new AdSelectionManager(context);
    }

    public AdSelectionManager(Context context) {}

    public void getAdSelectionData(
            @NonNull GetAdSelectionDataRequest request,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<GetAdSelectionDataOutcome, Exception> receiver) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void persistAdSelectionResult(
            @NonNull PersistAdSelectionResultRequest request,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<AdSelectionOutcome, Exception> receiver) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void selectAds(
            @NonNull AdSelectionConfig adSelectionConfig,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<AdSelectionOutcome, Exception> receiver) {
        Objects.requireNonNull(adSelectionConfig);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void selectAds(
            @NonNull AdSelectionFromOutcomesConfig adSelectionFromOutcomesConfig,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<AdSelectionOutcome, Exception> receiver) {
        Objects.requireNonNull(adSelectionFromOutcomesConfig);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void reportImpression(
            @NonNull ReportImpressionRequest request,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> receiver) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void reportEvent(
            @NonNull ReportEventRequest request,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> receiver) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void setAppInstallAdvertisers(
            @NonNull SetAppInstallAdvertisersRequest request,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> receiver) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service."));
    }

    public void updateAdCounterHistogram(
            @NonNull UpdateAdCounterHistogramRequest updateAdCounterHistogramRequest,
            @NonNull @CallbackExecutor Executor executor,
            @NonNull OutcomeReceiver<Object, Exception> receiver) {
        Objects.requireNonNull(updateAdCounterHistogramRequest);
        Objects.requireNonNull(executor);
        Objects.requireNonNull(receiver);
        receiver.onError(new IllegalStateException("Unable to find the AdSelection service"));
    }

}
