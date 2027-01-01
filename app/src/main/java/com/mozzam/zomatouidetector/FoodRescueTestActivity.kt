
package com.mozzam.zomatouidetector

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class FoodRescueTestActivity : Activity() {

    private val backgroundColor = Color.rgb(250, 247, 244)
    private val cardColor = Color.WHITE
    private val accentColor = Color.rgb(226, 55, 68)
    private val textColor = Color.rgb(45, 45, 45)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(cardColor)
            elevation = dp(6).toFloat()
        }

        // Header
        card.addView(createText(
            "FOOD RESCUE",
            25f,
            accentColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 20)

        // Cancellation message
        card.addView(createText(
            "An order was just cancelled.",
            20f,
            textColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 22)

        // Price section
        card.addView(createText(
            "Claim at just",
            16f,
            Color.DKGRAY,
            false,
            Gravity.CENTER
        ))

        addSpacing(card, 8)

        card.addView(createText(
            "₹322   ₹175",
            30f,
            accentColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 22)

        // Food freshness information
        card.addView(createText(
            "Freshly prepared",
            17f,
            textColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 10)

        card.addView(createText(
            "Safely sealed",
            17f,
            textColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 20)

        // Delivery time
        card.addView(createText(
            "7 mins",
            18f,
            textColor,
            true,
            Gravity.CENTER
        ))

        addSpacing(card, 22)

        // View button
        val viewButton = Button(this).apply {
            text = "View"
            textSize = 16f
            isAllCaps = false
            setBackgroundColor(accentColor)
            setTextColor(Color.WHITE)
        }

        card.addView(viewButton)

        addSpacing(card, 18)

        // Countdown and food wastage message
        card.addView(createText(
            "Claim in 6:49 mins and reduce food wastage",
            14f,
            Color.DKGRAY,
            false,
            Gravity.CENTER
        ))

        root.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val scrollView = ScrollView(this).apply {
            addView(root)
        }

        setContentView(scrollView)
    }

    private fun createText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean,
        gravity: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            this.gravity = gravity
            typeface = if (bold) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.DEFAULT
            }
        }
    }

    private fun addSpacing(
        parent: LinearLayout,
        height: Int
    ) {
        parent.addView(
            android.view.View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
