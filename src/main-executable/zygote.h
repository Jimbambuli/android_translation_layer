#ifndef ZYGOTE_H
#define ZYGOTE_H

#include <jni.h>

/* serves the main process's requests for processes on fd; returns only in a process it forked */
void zygote_run(JNIEnv *env, int fd);

/* main.c: the native bridge's PreInitializeNativeBridge() for the app, its instruction set or NULL */
const char *pre_initialize_native_bridge(void);

#endif
