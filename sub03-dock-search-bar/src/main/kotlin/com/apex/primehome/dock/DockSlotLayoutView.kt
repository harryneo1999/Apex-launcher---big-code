package com.apex.primehome.dock

import android.content.Context
import android.view.ViewGroup

/**
 * Equal-width slot container for a single dock page, enforcing configured column count
 * and optional label visibility.
 */
class DockSlotLayoutView(context: Context) : ViewGroup(context) {

    var columns: Int = 5
        set(value) {
            field = value.coerceIn(3, 9)
            requestLayout()
        }

    var horizontalPaddingPx: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)

        val usableW = (w - horizontalPaddingPx * 2).coerceAtLeast(columns)
        val slotW = usableW / columns
        val count = childCount.coerceAtMost(columns)
        for (i in 0 until count) {
            val child = getChildAt(i)
            child.measure(
                MeasureSpec.makeMeasureSpec(slotW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST)
            )
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = r - l
        val h = b - t
        val usableW = (w - horizontalPaddingPx * 2).coerceAtLeast(columns)
        val slotW = usableW / columns
        val count = childCount.coerceAtMost(columns)
        for (i in 0 until count) {
            val child = getChildAt(i)
            val left = horizontalPaddingPx + i * slotW
            child.layout(left, 0, left + slotW, h)
        }
    }
}
