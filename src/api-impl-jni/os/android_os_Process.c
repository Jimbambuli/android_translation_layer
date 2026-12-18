#include <errno.h>
#include <grp.h>
#include <pwd.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <time.h>
#include <unistd.h>

#include "../generated_headers/android_os_Process.h"

JNIEXPORT jboolean JNICALL Java_android_os_Process_is64Bit(JNIEnv *env, jclass this)
{
#ifdef __LP64__
	return 1;
#else
	return 0;
#endif
}

/* AOSP android_util_Process.cpp signalExceptionForPriorityError() */
static void throw_priority_error(JNIEnv *env, int err, int tid)
{
	const char *class_name = "java/lang/RuntimeException";
	char msg[64] = "Unknown error";
	switch (err) {
		case EINVAL:
			class_name = "java/lang/IllegalArgumentException";
			snprintf(msg, sizeof(msg), "Invalid argument: %d", tid);
			break;
		case ESRCH:
			class_name = "java/lang/IllegalArgumentException";
			snprintf(msg, sizeof(msg), "Given thread %d does not exist", tid);
			break;
		case EPERM:
			class_name = "java/lang/SecurityException";
			snprintf(msg, sizeof(msg), "No permission to modify given thread %d", tid);
			break;
		case EACCES:
			class_name = "java/lang/SecurityException";
			snprintf(msg, sizeof(msg), "No permission to set the priority of %d", tid);
			break;
	}
	(*env)->ThrowNew(env, (*env)->FindClass(env, class_name), msg);
}

/* AOSP android_os_Process_getThreadPriority(): errors as for setThreadPriority() */
JNIEXPORT jint JNICALL Java_android_os_Process_getThreadPriority(JNIEnv *env, jclass this, jint tid)
{
	errno = 0;
	jint pri = getpriority(PRIO_PROCESS, tid);
	if (errno != 0)
		throw_priority_error(env, errno, tid);
	return pri;
}

static int is_own_thread(int tid)
{
	char path[64];
	snprintf(path, sizeof(path), "/proc/self/task/%d", tid);
	return tid == 0 || access(path, F_OK) == 0;
}

/* AOSP android_os_Process_setThreadPriority() -> androidSetThreadPriority(): the thread's Linux niceness
 * (setpriority()); the scheduling policy/cgroup part (SCHED_SP_BACKGROUND/FOREGROUND task profiles) has no
 * counterpart here. An Android device lets an app give its own threads any niceness (init: setrlimit nice
 * 40 40). A desktop session usually does not: without CAP_SYS_NICE the kernel lowers a thread's niceness only
 * down to 20 - RLIMIT_NICE, and with RLIMIT_NICE 0 (the usual default, also in Flatpak) not at all (EACCES).
 * Failing there would break every HandlerThread started from a thread with a higher niceness (its run() sets
 * its priority), so for the app's own threads the niceness goes as low as the limit allows; the other errors
 * are reported as AOSP does. */
JNIEXPORT void JNICALL Java_android_os_Process_setThreadPriorityNative(JNIEnv *env, jclass this, jint tid, jint pri)
{
	errno = 0;
	int cur = getpriority(PRIO_PROCESS, tid);
	if (errno != 0) {
		throw_priority_error(env, errno, tid);
		return;
	}
	if (cur == pri)
		return;
	if (setpriority(PRIO_PROCESS, tid, pri) == 0)
		return;
	int err = errno;
	if (err != EACCES || pri > cur || !is_own_thread(tid)) {
		throw_priority_error(env, err, tid);
		return;
	}
	struct rlimit rlim;
	int lowest = cur;
	if (getrlimit(RLIMIT_NICE, &rlim) == 0 && rlim.rlim_cur != RLIM_INFINITY && rlim.rlim_cur > 0 && 20 - (int)rlim.rlim_cur < cur)
		lowest = 20 - (int)rlim.rlim_cur;
	if (lowest < cur && setpriority(PRIO_PROCESS, tid, lowest > pri ? lowest : pri) != 0) {
		throw_priority_error(env, errno, tid);
		return;
	}
	static int warned = 0;
	if (!warned) {
		warned = 1;
		fprintf(stderr, "Process.setThreadPriority: niceness %d for thread %d is below what RLIMIT_NICE allows, it gets %d\n",
		        pri, tid, lowest > pri ? lowest : pri);
	}
}

JNIEXPORT jlong JNICALL Java_android_os_Process_getElapsedCpuTime(JNIEnv *env, jclass this)
{
	struct timespec now;
	if (clock_gettime(CLOCK_PROCESS_CPUTIME_ID, &now) != 0)
		return 0;
	return now.tv_sec * 1000 + now.tv_nsec / 1000000;
}

/* AOSP android_util_Process.cpp: a name of digits only is the id itself, any other name is looked up in the user
 * and group database of the process (on Android bionic's, here the host's); -1 if it has none */
static jint id_for_name(JNIEnv *env, jstring name, jboolean group)
{
	if (name == NULL) {
		(*env)->ThrowNew(env, (*env)->FindClass(env, "java/lang/NullPointerException"), NULL);
		return -1;
	}
	const char *str = (*env)->GetStringUTFChars(env, name, NULL);
	jint id = -1;
	size_t n = strlen(str);
	if (n > 0) {
		size_t i;
		for (i = 0; i < n && str[i] >= '0' && str[i] <= '9'; i++)
			;
		if (i == n) {
			id = atoi(str);
		} else if (group) {
			struct group *grp = getgrnam(str);
			id = grp ? grp->gr_gid : -1;
		} else {
			struct passwd *pwd = getpwnam(str);
			id = pwd ? pwd->pw_uid : -1;
		}
	}
	(*env)->ReleaseStringUTFChars(env, name, str);
	return id;
}

JNIEXPORT jint JNICALL Java_android_os_Process_getUidForName(JNIEnv *env, jclass this, jstring name)
{
	return id_for_name(env, name, JNI_FALSE);
}

JNIEXPORT jint JNICALL Java_android_os_Process_getGidForName(JNIEnv *env, jclass this, jstring name)
{
	return id_for_name(env, name, JNI_TRUE);
}
