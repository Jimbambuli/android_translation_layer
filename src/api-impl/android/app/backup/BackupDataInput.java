/*
 * Copyright (C) 2009 The Android Open Source Project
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

package android.app.backup;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.FileDescriptor;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Provides the structured interface through which a {@link BackupAgent} reads
 * information from the backup data set, via its
 * {@link BackupAgent#onRestore(BackupDataInput, int, android.os.ParcelFileDescriptor) onRestore()}
 * method.
 *
 * ATL: AOSP reads the stream with the native BackupDataReader of libandroidfw (BackupData.cpp) through
 * android_backup_BackupDataInput.cpp; this is a Java port of that reader with the same return codes.
 */
public class BackupDataInput {
	private static final int BACKUP_HEADER_ENTITY_V1 = 0x61746144; // Data
	private static final int ENTITY_HEADER_SIZE = 12; // type, keyLen, dataSize (little endian)

	private final FileDescriptor mFd;
	private long mPos;
	private long mDataEndPos;
	private boolean mDone;
	private int mStatus; // 0 or a positive errno, like status_t of BackupDataReader
	private int mHeaderType;

	private EntityHeader mHeader = new EntityHeader();
	private boolean mHeaderReady;

	private static class EntityHeader {
		String key;
		int dataSize;
	}

	/** @hide */
	public BackupDataInput(FileDescriptor fd) {
		if (fd == null) throw new NullPointerException();
		mFd = fd;
		try {
			mPos = Os.lseek(fd, 0, OsConstants.SEEK_CUR);
		} catch (ErrnoException e) {
			throw new RuntimeException("Native initialization failed with fd=" + fd);
		}
	}

	/**
	 * Extract the next entity header from the restore stream.  After this method
	 * return success, the {@link #getKey()} and {@link #getDataSize()} methods can
	 * be used to inspect the entity that is now available for processing.
	 *
	 * @return <code>true</code> when there is an entity ready for consumption from the
	 *    restore stream, <code>false</code> if the restore stream has been fully consumed.
	 * @throws IOException if an error occurred while reading the restore stream
	 */
	public boolean readNextHeader() throws IOException {
		int result = readNextHeader_native(mHeader);
		if (result == 0) {
			// read successfully
			mHeaderReady = true;
			return true;
		} else if (result > 0) {
			// done
			mHeaderReady = false;
			return false;
		} else {
			// error
			mHeaderReady = false;
			throw new IOException("failed: 0x" + Integer.toHexString(result));
		}
	}

	/**
	 * Report the key associated with the current entity in the restore stream
	 * @return the current entity's key string
	 * @throws IllegalStateException if the next record header has not yet been read
	 */
	public String getKey() {
		if (mHeaderReady) {
			return mHeader.key;
		} else {
			throw new IllegalStateException("Entity header not read");
		}
	}

	/**
	 * Report the size in bytes of the data associated with the current entity in the
	 * restore stream.
	 *
	 * @return The size of the record's raw data, in bytes
	 * @throws IllegalStateException if the next record header has not yet been read
	 */
	public int getDataSize() {
		if (mHeaderReady) {
			return mHeader.dataSize;
		} else {
			throw new IllegalStateException("Entity header not read");
		}
	}

	/**
	 * Read a record's raw data from the restore stream.  The record's header must first
	 * have been processed by the {@link #readNextHeader()} method.  Multiple calls to
	 * this method may be made in order to process the data in chunks; not all of it
	 * must be read in a single call.  Once all of the raw data for the current entity
	 * has been read, further calls to this method will simply return zero.
	 *
	 * @param data An allocated byte array of at least 'size' bytes
	 * @param offset Offset within the 'data' array at which the data will be placed
	 *    when read from the stream
	 * @param size The number of bytes to read in this pass
	 * @return The number of bytes of data read.  Once all of the data for this entity
	 *    has been read, further calls to this method will return zero.
	 * @throws IOException if an error occurred when trying to read the restore data stream
	 */
	public int readEntityData(byte[] data, int offset, int size) throws IOException {
		if (mHeaderReady) {
			int result = readEntityData_native(data, offset, size);
			if (result >= 0) {
				return result;
			} else {
				throw new IOException("result=0x" + Integer.toHexString(result));
			}
		} else {
			throw new IllegalStateException("Entity header not read");
		}
	}

	/**
	 * Consume the current entity's data without extracting it into a buffer
	 * for further processing.  This allows a {@link android.app.backup.BackupAgent} to
	 * efficiently discard obsolete or otherwise uninteresting records during the
	 * restore operation.
	 *
	 * @throws IOException if an error occurred when trying to read the restore data stream
	 */
	public void skipEntityData() throws IOException {
		if (mHeaderReady) {
			skipEntityData_native();
		} else {
			throw new IllegalStateException("Entity header not read");
		}
	}

	/* the native part: BackupDataReader and its JNI wrapper */

	// read() of BackupDataReader: the number of bytes read, -1 with mStatus set on an error
	private int read(byte[] buffer, int offset, int size) {
		try {
			return Os.read(mFd, buffer, offset, size);
		} catch (ErrnoException e) {
			mStatus = e.errno;
			return -1;
		} catch (java.io.InterruptedIOException e) {
			mStatus = OsConstants.EINTR;
			return -1;
		}
	}

	// CHECK_SIZE(): false (and the status set) if fewer bytes were read than expected
	private boolean checkSize(int actual, int expected) {
		if (actual != expected) {
			if (actual == 0) {
				mStatus = OsConstants.EIO;
				mDone = true;
			} else if (actual > 0) {
				mStatus = OsConstants.EIO; // AOSP: errno, which a short read leaves unchanged
			}
			return false;
		}
		return true;
	}

	private int skipPadding() {
		final int[] roundUp = {0, 3, 2, 1};
		int paddingSize = roundUp[(int)(mPos % 4)];
		if (paddingSize > 0) {
			int amt = read(new byte[paddingSize], 0, paddingSize);
			if (!checkSize(amt, paddingSize))
				return mStatus;
			mPos += amt;
		}
		return 0;
	}

	private int readNextHeader(boolean[] done) {
		done[0] = mDone;
		if (mStatus != 0) {
			return mStatus;
		}

		int amt = skipPadding();
		if (amt == OsConstants.EIO) {
			done[0] = mDone = true;
			return 0;
		} else if (amt != 0) {
			return amt;
		}
		byte[] header = new byte[ENTITY_HEADER_SIZE];
		amt = read(header, 0, header.length);
		done[0] = mDone = (amt == 0);
		if (done[0]) {
			return 0;
		}
		if (!checkSize(amt, header.length))
			return mStatus;
		mPos += header.length;

		ByteBuffer buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
		mHeaderType = buf.getInt();
		if (mHeaderType == BACKUP_HEADER_ENTITY_V1) {
			int keyLen = buf.getInt();
			if (keyLen <= 0) {
				mStatus = OsConstants.EINVAL;
				return mStatus;
			}
			int dataSize = buf.getInt();

			byte[] key = new byte[keyLen + 1];
			amt = read(key, 0, key.length);
			if (!checkSize(amt, key.length))
				return mStatus;
			mHeader.key = new String(key, 0, keyLen, StandardCharsets.UTF_8);
			mHeader.dataSize = dataSize;
			mPos += key.length;
			int err = skipPadding();
			if (err != 0) {
				mStatus = err;
				return err;
			}
			mDataEndPos = mPos + dataSize;
		} else {
			mStatus = OsConstants.EINVAL;
		}
		return mStatus;
	}

	private int readNextHeader_native(EntityHeader entity) {
		boolean[] done = new boolean[1];
		int err = readNextHeader(done);
		if (done[0]) {
			return 1;
		}
		if (err != 0) {
			return err < 0 ? err : -1;
		}
		return 0; // the key and data size are in mHeader already
	}

	private int readEntityData_native(byte[] data, int offset, int size) {
		if (data.length < (size + offset)) {
			// size mismatch
			return -1;
		}
		if (mStatus != 0) {
			return -1;
		}
		long remaining = mDataEndPos - mPos;
		if (remaining <= 0) {
			return 0;
		}
		if (size > remaining) {
			size = (int)remaining;
		}
		int amt = read(data, offset, size);
		if (amt < 0) {
			return -1;
		}
		if (amt == 0) {
			mStatus = OsConstants.EIO;
			mDone = true;
		}
		mPos += amt;
		return amt;
	}

	private int skipEntityData_native() {
		if (mStatus != 0) {
			return mStatus;
		}
		if (mHeaderType != BACKUP_HEADER_ENTITY_V1) {
			return OsConstants.EINVAL;
		}
		if (mHeader.dataSize > 0) {
			try {
				mPos = Os.lseek(mFd, mDataEndPos, OsConstants.SEEK_SET);
			} catch (ErrnoException e) {
				return e.errno;
			}
		}
		int err = skipPadding();
		if (err != 0) {
			mStatus = err;
			return err;
		}
		return 0;
	}
}
