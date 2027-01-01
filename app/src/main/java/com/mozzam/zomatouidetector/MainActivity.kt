package com.mozzam.zomatouidetector

import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("zomato_detector", MODE_PRIVATE)
        val count = prefs.getInt("offer_count", 0)

        val tv = TextView(this)
        tv.text = "Food Rescue offers detected: $count"
        tv.textSize = 24f
        tv.gravity = Gravity.CENTER
        setContentView(tv)
    }
}