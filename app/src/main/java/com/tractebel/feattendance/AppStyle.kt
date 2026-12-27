package com.tractebel.feattendance

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.TextView

object AppStyle {

    val NAVY = Color.rgb(16, 44, 82)
    val GREEN = Color.rgb(22, 128, 75)
    val RED = Color.rgb(195, 52, 59)
    val BACKGROUND = Color.rgb(245, 247, 250)
    val WHITE = Color.WHITE
    val TEXT = Color.rgb(23, 38, 61)
    val MUTED = Color.rgb(100, 116, 139)

    fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density)
            .toInt()
    }

    fun roundedBackground(
        context: Context,
        color: Int,
        radius: Int = 14
    ): GradientDrawable {

        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(context, radius).toFloat()
        }
    }

    fun styleButton(
        button: Button,
        color: Int
    ) {
        button.apply {
            background = roundedBackground(context, color, 12)
            setTextColor(WHITE)
            textSize = 15f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(context, 52)
            elevation = dp(context, 2).toFloat()
        }
    }

    fun styleTitle(textView: TextView) {
        textView.apply {
            setTextColor(NAVY)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    fun styleLabel(textView: TextView) {
        textView.apply {
            setTextColor(TEXT)
            textSize = 16f
        }
    }

    fun styleCard(view: View) {
        view.apply {
            background = roundedBackground(context, WHITE, 16)
            elevation = dp(context, 3).toFloat()
        }
    }
}