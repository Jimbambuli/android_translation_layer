package android.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.os.Build;
import android.util.AttributeSet;
import android.atl.annotation.Export;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import com.android.internal.R;

public class ScrollView extends FrameLayout {
	private boolean mFillViewport;
	private final Rect mTempRect = new Rect();

	public ScrollView(Context context, AttributeSet attrs) {
		this(context, attrs, R.attr.scrollViewStyle);
	}

	public ScrollView(Context context, AttributeSet attrs, int defStyleAttr) {
		this(context, attrs, defStyleAttr, 0);
	}

	public ScrollView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
		super(context, attrs, defStyleAttr, defStyleRes);
		final TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ScrollView, defStyleAttr, defStyleRes);
		setFillViewport(a.getBoolean(R.styleable.ScrollView_fillViewport, false));
		a.recycle();
	}

	public ScrollView(Context context) {
		super(context);
	}

	@Override
	protected native long native_constructor(Context context, AttributeSet attrs);
	@Override
	protected native void native_addView(long widget, long child, int index, ViewGroup.LayoutParams params);
	@Override
	protected native void native_removeView(long widget, long child);
	private native void native_scrollTo(long widget, int x, int y, boolean relative);

	/** AOSP smoothScrollBy(): scroll by (dx, dy) within the scroll range; GTK holds the position */
	public final void smoothScrollBy(int dx, int dy) {
		if (getChildCount() == 0) {
			// Nothing to do.
			return;
		}
		gtk(() -> native_scrollTo(widget, dx, dy, true));
	}

	/** AOSP smoothScrollTo() = smoothScrollBy(x - scrollX, y - scrollY), with the position taken from GTK */
	public final void smoothScrollTo(int x, int y) {
		if (getChildCount() == 0)
			return;
		gtk(() -> native_scrollTo(widget, x, y, false));
	}

	/* AOSP ScrollView.scrollTo(): the position within the scroll range. The position lives in GTK's adjustments
	 * (which clamp it the same way); View.scrollTo() follows when they change (gtkScrollChanged()) */
	@Override
	public void scrollTo(int x, int y) {
		if (getChildCount() > 0) {
			gtk(() -> native_scrollTo(widget, x, y, false));
		}
	}

	/* called from native code when GTK's adjustments change: AOSP ScrollView moves by View.scrollTo() (from
	 * scrollTo(), computeScroll() and onOverScrolled()), which keeps getScrollX()/getScrollY() and calls
	 * onScrollChanged() and the OnScrollChangeListener */
	@Export
	private void gtkScrollChanged(int x, int y) {
		super.scrollTo(x, y);
	}

	@Override
	public boolean onInterceptTouchEvent(MotionEvent event) {
		return native_gtkEventPropagation();
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		return native_gtkEventPropagation();
	}

	/* the children's positions in Java do not follow the GTK scrolling: as with the touches
	 * (onInterceptTouchEvent()), the wheel goes on along GTK's path to the children and the ScrollView.
	 * Without a scroll range (a child no taller than the view) nothing scrolls and the children stay where Java
	 * has them: as on AOSP (onGenericMotionEvent() does not consume ACTION_SCROLL then), the children get the
	 * event and an unhandled one goes back to the parent in Java (Chromium's CompositorViewHolder). */
	@Override
	protected boolean dispatchGenericPointerEvent(MotionEvent event) {
		if (getScrollRange() == 0)
			return super.dispatchGenericPointerEvent(event);
		return native_gtkEventPropagation();
	}

	/* AOSP getScrollRange() */
	private int getScrollRange() {
		int scrollRange = 0;
		if (getChildCount() > 0) {
			View child = getChildAt(0);
			scrollRange = Math.max(0, child.getHeight() - (getHeight() - getPaddingBottom() - getPaddingTop()));
		}
		return scrollRange;
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		int width = 0;
		int height = 0;
		if (getChildCount() > 0) {
			View child = getChildAt(0);
			ViewGroup.LayoutParams lp = child.getLayoutParams();
			int childWidthMeasureSpec = getChildMeasureSpec(widthMeasureSpec, 0, lp.width);
			int childHeightMeasureSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
			child.measure(childWidthMeasureSpec, childHeightMeasureSpec);
			width = child.getMeasuredWidth();
			height = child.getMeasuredHeight();
		}
		setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));

		/* AOSP ScrollView.onMeasure(): with fillViewport, a child smaller than the viewport is measured again
		 * to fill it */
		if (!mFillViewport)
			return;
		if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED)
			return;
		if (getChildCount() > 0) {
			final View child = getChildAt(0);
			final int widthPadding;
			final int heightPadding;
			final ViewGroup.LayoutParams lp = child.getLayoutParams();
			final ViewGroup.MarginLayoutParams mlp = lp instanceof ViewGroup.MarginLayoutParams ? (ViewGroup.MarginLayoutParams)lp : new ViewGroup.MarginLayoutParams(lp);
			if (getContext().getApplicationInfo().targetSdkVersion >= Build.VERSION_CODES.M) {
				widthPadding = getPaddingLeft() + getPaddingRight() + mlp.leftMargin + mlp.rightMargin;
				heightPadding = getPaddingTop() + getPaddingBottom() + mlp.topMargin + mlp.bottomMargin;
			} else {
				widthPadding = getPaddingLeft() + getPaddingRight();
				heightPadding = getPaddingTop() + getPaddingBottom();
			}
			final int desiredHeight = getMeasuredHeight() - heightPadding;
			if (child.getMeasuredHeight() < desiredHeight) {
				final int childWidthMeasureSpec = getChildMeasureSpec(widthMeasureSpec, widthPadding, lp.width);
				final int childHeightMeasureSpec = MeasureSpec.makeMeasureSpec(desiredHeight, MeasureSpec.EXACTLY);
				child.measure(childWidthMeasureSpec, childHeightMeasureSpec);
			}
		}
	}

	public boolean isFillViewport() {
		return mFillViewport;
	}

	public void setFillViewport(boolean fillViewport) {
		if (fillViewport != mFillViewport) {
			mFillViewport = fillViewport;
			requestLayout();
		}
	}

	public boolean fullScroll(int direction) {
		return true;
	}

	/** AOSP pageScroll(): scroll one page (the view height) up or down. ATL has no Java scroll position (GTK holds it), so the
	 * scroll is relative and GTK limits it to the range; the focus change of scrollAndFocus() is not done. */
	public boolean pageScroll(int direction) {
		if (getChildCount() == 0)
			return false;
		final int height = getHeight();
		smoothScrollBy(0, direction == View.FOCUS_DOWN ? height : -height);
		return true;
	}

	/** AOSP getMaxScrollAmount() with MAX_SCROLL_FACTOR 0.5 */
	public int getMaxScrollAmount() {
		return (int)(0.5f * (getBottom() - getTop()));
	}

	/** AOSP fling(): the distance comes from the OverScroller fling (AOSP range 0..child height - viewport, start at the
	 * current position); ATL does not know the position, so the range is unbounded, GTK limits the result, and the scroll
	 * happens at once instead of animated. */
	public void fling(int velocityY) {
		if (getChildCount() > 0) {
			OverScroller scroller = new OverScroller(getContext());
			scroller.fling(0, 0, 0, velocityY, 0, 0, -(1 << 28), 1 << 28, 0, 0);
			smoothScrollBy(0, scroller.getFinalY());
		}
	}

	/** AOSP executeKeyEvent(): keys that scroll */
	public boolean executeKeyEvent(KeyEvent event) {
		if (getChildCount() == 0)
			return false;
		boolean handled = false;
		if (event.getAction() == KeyEvent.ACTION_DOWN) {
			switch (event.getKeyCode()) {
				case KeyEvent.KEYCODE_DPAD_UP:
					if (!event.isAltPressed()) {
						handled = arrowScroll(View.FOCUS_UP);
					} else {
						handled = fullScroll(View.FOCUS_UP);
					}
					break;
				case KeyEvent.KEYCODE_DPAD_DOWN:
					if (!event.isAltPressed()) {
						handled = arrowScroll(View.FOCUS_DOWN);
					} else {
						handled = fullScroll(View.FOCUS_DOWN);
					}
					break;
				case KeyEvent.KEYCODE_MOVE_HOME:
					handled = fullScroll(View.FOCUS_UP);
					break;
				case KeyEvent.KEYCODE_MOVE_END:
					handled = fullScroll(View.FOCUS_DOWN);
					break;
				case KeyEvent.KEYCODE_PAGE_UP:
					handled = pageScroll(View.FOCUS_UP);
					break;
				case KeyEvent.KEYCODE_PAGE_DOWN:
					handled = pageScroll(View.FOCUS_DOWN);
					break;
				case KeyEvent.KEYCODE_SPACE:
					handled = pageScroll(event.isShiftPressed() ? View.FOCUS_UP : View.FOCUS_DOWN);
					break;
			}
		}
		return handled;
	}

	/**
	 * Handle scrolling in response to an up or down arrow click.
	 *
	 * @param direction The direction corresponding to the arrow key that was
	 *                  pressed
	 * @return True if we consumed the event, false otherwise
	 */
	public boolean arrowScroll(int direction) {

		View currentFocused = findFocus();
		if (currentFocused == this) currentFocused = null;

		View nextFocused = FocusFinder.getInstance().findNextFocus(this, currentFocused, direction);

		final int maxJump = getMaxScrollAmount();

		if (nextFocused != null && isWithinDeltaOfScreen(nextFocused, maxJump, getHeight())) {
			nextFocused.getDrawingRect(mTempRect);
			offsetDescendantRectToMyCoords(nextFocused, mTempRect);
			int scrollDelta = computeScrollDeltaToGetChildRectOnScreen(mTempRect);
			doScrollY(scrollDelta);
			nextFocused.requestFocus(direction);
		} else {
			// no new focus
			int scrollDelta = maxJump;

			if (direction == View.FOCUS_UP && getScrollY() < scrollDelta) {
				scrollDelta = getScrollY();
			} else if (direction == View.FOCUS_DOWN) {
				if (getChildCount() > 0) {
					int daBottom = getChildAt(0).getBottom();
					int screenBottom = getScrollY() + getHeight() - getPaddingBottom();
					if (daBottom - screenBottom < maxJump) {
						scrollDelta = daBottom - screenBottom;
					}
				}
			}
			if (scrollDelta == 0) {
				return false;
			}
			doScrollY(direction == View.FOCUS_DOWN ? scrollDelta : -scrollDelta);
		}

		if (currentFocused != null && currentFocused.isFocused()
		    && isOffScreen(currentFocused)) {
			// previously focused item still has focus and is off screen, give
			// it up (take it back to ourselves)
			// (also, need to temporarily force FOCUS_BEFORE_DESCENDANTS so we are
			// sure to get it)
			final int descendantFocusability = getDescendantFocusability(); // save
			setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
			requestFocus();
			setDescendantFocusability(descendantFocusability); // restore
		}
		return true;
	}

	/**
	 * @return whether the descendant of this scroll view is scrolled off
	 *  screen.
	 */
	private boolean isOffScreen(View descendant) {
		return !isWithinDeltaOfScreen(descendant, 0, getHeight());
	}

	/**
	 * @return whether the descendant of this scroll view is within delta
	 *  pixels of being on the screen.
	 */
	private boolean isWithinDeltaOfScreen(View descendant, int delta, int height) {
		descendant.getDrawingRect(mTempRect);
		offsetDescendantRectToMyCoords(descendant, mTempRect);

		return (mTempRect.bottom + delta) >= getScrollY()
		    && (mTempRect.top - delta) <= (getScrollY() + height);
	}

	/**
	 * Smooth scroll by a Y delta (AOSP: scrollBy() without smooth scrolling; GTK moves at once either way)
	 *
	 * @param delta the number of pixels to scroll by on the Y axis
	 */
	private void doScrollY(int delta) {
		if (delta != 0) {
			if (mSmoothScrollingEnabled) {
				smoothScrollBy(0, delta);
			} else {
				scrollBy(0, delta);
			}
		}
	}

	/* AOSP: whether arrowScroll() scrolls smoothly */
	private boolean mSmoothScrollingEnabled = true;

	public boolean isSmoothScrollingEnabled() {
		return mSmoothScrollingEnabled;
	}

	public void setSmoothScrollingEnabled(boolean smoothScrollingEnabled) {
		mSmoothScrollingEnabled = smoothScrollingEnabled;
	}

	/* AOSP: a child's pressed state is delayed, as the touch may start a scroll */
	@Override
	public boolean shouldDelayChildPressedState() {
		return true;
	}

	/* AOSP setTopEdgeEffectColor() and friends: the colors are kept, ATL draws no edge glow */
	private int mEdgeGlowTopColor = 0xff000000;
	private int mEdgeGlowBottomColor = 0xff000000;

	public void setEdgeEffectColor(int color) {
		setTopEdgeEffectColor(color);
		setBottomEdgeEffectColor(color);
	}

	public void setBottomEdgeEffectColor(int color) {
		mEdgeGlowBottomColor = color;
		invalidate();
	}

	public void setTopEdgeEffectColor(int color) {
		mEdgeGlowTopColor = color;
		invalidate();
	}

	public int getTopEdgeEffectColor() {
		return mEdgeGlowTopColor;
	}

	public int getBottomEdgeEffectColor() {
		return mEdgeGlowBottomColor;
	}

	/** AOSP computeScrollDeltaToGetChildRectOnScreen(): how far to scroll to show rect (child coordinates); the fading edge
	 * length is 0 as ATL draws no fading edges (AOSP getVerticalFadingEdgeLength() is 0 unless one is enabled) */
	protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
		if (getChildCount() == 0)
			return 0;

		int height = getHeight();
		int screenTop = getScrollY();
		int screenBottom = screenTop + height;

		int scrollYDelta = 0;

		if (rect.bottom > screenBottom && rect.top > screenTop) {
			// need to move down to get it in view: move down just enough so that the entire rectangle is in view (or at least
			// the first screen size chunk of it).
			if (rect.height() > height) {
				// just enough to get screen size chunk on
				scrollYDelta += (rect.top - screenTop);
			} else {
				// get entire rect at bottom of screen
				scrollYDelta += (rect.bottom - screenBottom);
			}

			// make sure we aren't scrolling beyond the end of our content
			int bottom = getChildAt(0).getBottom();
			int distanceToBottom = bottom - screenBottom;
			scrollYDelta = Math.min(scrollYDelta, distanceToBottom);

		} else if (rect.top < screenTop && rect.bottom < screenBottom) {
			// need to move up to get it in view: move up just enough so that entire rectangle is in view (or at least the first
			// screen size chunk)
			if (rect.height() > height) {
				// screen size chunk
				scrollYDelta -= (screenBottom - rect.bottom);
			} else {
				// entire rect at top
				scrollYDelta -= (screenTop - rect.top);
			}

			// make sure we aren't scrolling any further than the top our content
			scrollYDelta = Math.max(scrollYDelta, -getScrollY());
		}
		return scrollYDelta;
	}
}
