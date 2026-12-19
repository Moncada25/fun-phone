package com.bookverse.contacts.ui.screens.dialer

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatEditText
import kotlin.math.roundToInt

internal class DialerEditText(context: Context) : AppCompatEditText(context) {
    var suppressTextWatcher: Boolean = false
    var suppressSelectionCallback: Boolean = false
    var onSelectionChangedListener: ((Int) -> Unit)? = null

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (!suppressSelectionCallback && !suppressTextWatcher && selStart == selEnd) {
            onSelectionChangedListener?.invoke(selStart)
        }
    }
}

internal fun AppCompatEditText.applySelectionVisuals(
    @ColorInt cursorColor: Int,
    @ColorInt selectionBackgroundColor: Int
) {
    highlightColor = selectionBackgroundColor
    tintCursorDrawable(cursorColor)
    tintSelectionHandles(cursorColor)
}

private fun AppCompatEditText.tintCursorDrawable(@ColorInt color: Int) {
    val cursorDrawable = textCursorDrawable?.mutate()?.apply {
        colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
    } ?: createCursorDrawable(color)
    textCursorDrawable = cursorDrawable
}

private fun AppCompatEditText.tintSelectionHandles(@ColorInt color: Int) {
    val attrs = intArrayOf(
        android.R.attr.textSelectHandle,
        android.R.attr.textSelectHandleLeft,
        android.R.attr.textSelectHandleRight
    )
    val typedArray = context.obtainStyledAttributes(attrs)
    val handles = try {
        List(attrs.size) { index ->
            typedArray.getDrawable(index)?.mutate()?.apply { setTint(color) }
        }
    } finally {
        typedArray.recycle()
    }

    handles.getOrNull(0)?.let { setTextSelectHandle(it) }
    handles.getOrNull(1)?.let { setTextSelectHandleLeft(it) }
    handles.getOrNull(2)?.let { setTextSelectHandleRight(it) }
}

private fun AppCompatEditText.createCursorDrawable(@ColorInt color: Int): Drawable {
    val widthPx = (resources.displayMetrics.density * 2f).roundToInt().coerceAtLeast(1)
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        setSize(widthPx, 0)
    }
}
