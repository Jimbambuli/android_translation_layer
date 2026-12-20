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

package android.app.appsearch;

import android.annotation.NonNull;

import com.android.internal.util.Preconditions;

import java.util.Objects;

/* AOSP: getSystemService(AppSearchManager.class) is null without the AppSearch service, so no instance reaches an
 * app; the session factories need the AppSearchSession family of classes, which ATL does not have */
public class AppSearchManager {
    AppSearchManager() {}

    public static final class SearchContext {
        final String mDatabaseName;

        SearchContext(@NonNull String databaseName) {
            mDatabaseName = Objects.requireNonNull(databaseName);
        }

        @NonNull
        public String getDatabaseName() {
            return mDatabaseName;
        }

        public static final class Builder {
            private final String mDatabaseName;
            private boolean mBuilt = false;

            public Builder(@NonNull String databaseName) {
                Objects.requireNonNull(databaseName);
                Preconditions.checkArgument(!databaseName.contains("/"), "Database name cannot contain '/'");
                mDatabaseName = databaseName;
            }

            @NonNull
            public SearchContext build() {
                Preconditions.checkState(!mBuilt, "Builder has already been used");
                mBuilt = true;
                return new SearchContext(mDatabaseName);
            }
        }
    }
}
