#include <gtk/gtk.h>

#include "../defines.h"
#include "../util.h"

#include "WrapperWidget.h"

#include "../generated_headers/android_widget_ScrollView.h"

/* the scroll position lives in GTK's adjustments; View's scrollX/scrollY follow them (ScrollView.gtkScrollChanged()) */
static void adjustment_value_changed_cb(GtkAdjustment *adjustment, GtkScrolledWindow *scrolled_window)
{
	GtkWidget *wrapper = gtk_widget_get_parent(GTK_WIDGET(scrolled_window));
	if (!WRAPPER_IS_WIDGET(wrapper) || !WRAPPER_WIDGET(wrapper)->jobj)
		return;
	JNIEnv *env = get_jni_env();
	J__ScrollView__gtkScrollChanged(env, WRAPPER_WIDGET(wrapper)->jobj,
	                                (int)gtk_adjustment_get_value(gtk_scrolled_window_get_hadjustment(scrolled_window)),
	                                (int)gtk_adjustment_get_value(gtk_scrolled_window_get_vadjustment(scrolled_window)));
	if ((*env)->ExceptionCheck(env)) {
		(*env)->ExceptionDescribe(env);
		(*env)->ExceptionClear(env);
	}
}

JNIEXPORT jlong JNICALL Java_android_widget_ScrollView_native_1constructor(JNIEnv *env, jobject this, jobject context, jobject attrs)
{
	GtkWidget *wrapper = g_object_ref_sink(wrapper_widget_new());
	GtkWidget *scrolled_window = gtk_scrolled_window_new();
	GtkWidget *viewport = gtk_viewport_new(NULL, NULL);
	gtk_scrollable_set_vscroll_policy(GTK_SCROLLABLE(viewport), GTK_SCROLL_NATURAL);
	wrapper_widget_set_child(WRAPPER_WIDGET(wrapper), scrolled_window);
	wrapper_widget_set_jobject(WRAPPER_WIDGET(wrapper), env, this);
	gtk_scrolled_window_set_child(GTK_SCROLLED_WINDOW(scrolled_window), viewport);
	gtk_widget_set_name(scrolled_window, "ScrollView");
	g_signal_connect(gtk_scrolled_window_get_hadjustment(GTK_SCROLLED_WINDOW(scrolled_window)), "value-changed", G_CALLBACK(adjustment_value_changed_cb), scrolled_window);
	g_signal_connect(gtk_scrolled_window_get_vadjustment(GTK_SCROLLED_WINDOW(scrolled_window)), "value-changed", G_CALLBACK(adjustment_value_changed_cb), scrolled_window);
	return _INTPTR(scrolled_window);
}

JNIEXPORT void JNICALL Java_android_widget_ScrollView_native_1addView(JNIEnv *env, jobject this, jlong widget_ptr, jlong child_ptr, jint index, jobject params)
{
	GtkScrolledWindow *widget = _PTR(widget_ptr);
	GtkWidget *viewport = gtk_scrolled_window_get_child(widget);
	GtkWidget *child = gtk_widget_get_parent(_PTR(child_ptr));

	gtk_viewport_set_child(GTK_VIEWPORT(viewport), child);
}

JNIEXPORT void JNICALL Java_android_widget_ScrollView_native_1removeView(JNIEnv *env, jobject this, jlong widget_ptr, jlong child_ptr)
{
	GtkScrolledWindow *widget = _PTR(widget_ptr);
	GtkWidget *viewport = gtk_scrolled_window_get_child(widget);

	gtk_viewport_set_child(GTK_VIEWPORT(viewport), NULL);
}

/* ScrollView.smoothScrollTo()/smoothScrollBy(): the scroll position lives in the GTK adjustments, which
 * clamp to the scroll range like AOSP's ScrollView (0..child height - viewport height) */
JNIEXPORT void JNICALL Java_android_widget_ScrollView_native_1scrollTo(JNIEnv *env, jobject this, jlong widget_ptr, jint x, jint y, jboolean relative)
{
	GtkScrolledWindow *widget = _PTR(widget_ptr);
	GtkAdjustment *h = gtk_scrolled_window_get_hadjustment(widget);
	GtkAdjustment *v = gtk_scrolled_window_get_vadjustment(widget);
	gtk_adjustment_set_value(h, (relative ? gtk_adjustment_get_value(h) : 0) + x);
	gtk_adjustment_set_value(v, (relative ? gtk_adjustment_get_value(v) : 0) + y);
}
