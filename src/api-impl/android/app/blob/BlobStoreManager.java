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

package android.app.blob;

import android.annotation.NonNull;

/* AOSP: getSystemService(BlobStoreManager.class) is null without the blob store service, so no instance reaches an app */
public class BlobStoreManager {
    BlobStoreManager() {}

    public void abandonSession(long sessionId) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public void acquireLease(@NonNull android.app.blob.BlobHandle blobHandle, int descriptionResId) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public void acquireLease(@NonNull android.app.blob.BlobHandle blobHandle, int descriptionResId, long leaseExpiryTimeMillis) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public void acquireLease(@NonNull android.app.blob.BlobHandle blobHandle, @NonNull java.lang.CharSequence description) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public void acquireLease(@NonNull android.app.blob.BlobHandle blobHandle, @NonNull java.lang.CharSequence description, long leaseExpiryTimeMillis) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public long createSession(@NonNull android.app.blob.BlobHandle blobHandle) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    @NonNull
    public java.util.List<android.app.blob.BlobHandle> getLeasedBlobs() throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public long getRemainingLeaseQuotaBytes() {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    @NonNull
    public android.os.ParcelFileDescriptor openBlob(@NonNull android.app.blob.BlobHandle blobHandle) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    @NonNull
    public android.app.blob.BlobStoreManager.Session openSession(long sessionId) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public void releaseLease(@NonNull android.app.blob.BlobHandle blobHandle) throws java.io.IOException {
        throw new UnsupportedOperationException("Blob store service is not available");
    }

    public static class Session implements java.io.Closeable {
        Session() {}

        public void abandon() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public void allowPackageAccess(@NonNull java.lang.String packageName, @NonNull byte[] certificate) throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public void allowPublicAccess() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public void allowSameSignatureAccess() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public void close() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public void commit(@NonNull java.util.concurrent.Executor executor, @NonNull java.util.function.Consumer<java.lang.Integer> resultCallback) throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public long getSize() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public boolean isPackageAccessAllowed(@NonNull java.lang.String packageName, @NonNull byte[] certificate) throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public boolean isPublicAccessAllowed() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        public boolean isSameSignatureAccessAllowed() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        @NonNull
        public android.os.ParcelFileDescriptor openRead() throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

        @NonNull
        public android.os.ParcelFileDescriptor openWrite(long offsetBytes, long lengthBytes) throws java.io.IOException {
            throw new UnsupportedOperationException("Blob store service is not available");
        }

    }
}
