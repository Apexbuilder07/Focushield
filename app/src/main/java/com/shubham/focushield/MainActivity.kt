package com.shubham.focushield

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("FocushieldPrefs", Context.MODE_PRIVATE)

        // 1. INTRO SPLASH SCREEN (Shubham's Branding Animation)
        val splashLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0D1117"))
            setPadding(48, 48, 48, 48)
        }

        val logoTitle = TextView(this).apply {
            text = "🛡️ FOCUSHield"
            textSize = 34f
            setTextColor(Color.parseColor("#58A6FF"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val devCredit = TextView(this).apply {
            text = "Built by Shubham"
            textSize = 16f
            setTextColor(Color.parseColor("#8B949E"))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 0)
        }

        val tagLine = TextView(this).apply {
            text = "Zero Distraction • Exam Mode"
            textSize = 13f
            setTextColor(Color.parseColor("#3FB950"))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
        }

        splashLayout.addView(logoTitle)
        splashLayout.addView(devCredit)
        splashLayout.addView(tagLine)
        setContentView(splashLayout)

        // Smooth Fade + Slide Up Animation
        val animSet = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0f, 1f).apply { duration = 1000 })
            addAnimation(TranslateAnimation(0f, 0f, 50f, 0f).apply { duration = 1000 })
        }
        logoTitle.startAnimation(animSet)
        devCredit.startAnimation(animSet)

        // 2. MAIN DASHBOARD (Loads after 2.4 seconds)
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1117"))
        }

        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val header = TextView(this).apply {
            text = "Focushield Control"
            textSize = 26f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }

        val subHeader = TextView(this).apply {
            text = "Created by Shubham • Exam Edition"
            textSize = 13f
            setTextColor(Color.parseColor("#8B949E"))
            setPadding(0, 8, 0, 40)
        }

        // Permission Button
        val permBtn = Button(this).apply {
            text = "1. Enable Shield Permission (Required)"
            setBackgroundColor(Color.parseColor("#238636"))
            setTextColor(Color.WHITE)
            setPadding(24, 24, 24, 24)
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Installed Apps mein 'Focushield' ON karo", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        // Toggle 1: Shorts & Reels Blocker (Max 3)
        val shortsSwitch = Switch(this).apply {
            text = "\nBlock Shorts/Reels after 3 videos"
            textSize = 17f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("block_shorts", true)
            setPadding(0, 48, 0, 24)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("block_shorts", isChecked).apply()
            }
        }

        // Toggle 2: Strict Study-Only Video Filter
        val studySwitch = Switch(this).apply {
            text = "\nStrict Study-Only YouTube Filter\n(Non-study videos auto-back)"
            textSize = 17f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("study_only", true)
            setPadding(0, 32, 0, 48)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("study_only", isChecked).apply()
            }
        }

        // Reset Shorts Counter Button
        val resetBtn = Button(this).apply {
            text = "Reset Today's Shorts Counter (0/3)"
            setBackgroundColor(Color.parseColor("#21262D"))
            setTextColor(Color.parseColor("#58A6FF"))
            setOnClickListener {
                prefs.edit().putInt("shorts_count", 0).apply()
                Toast.makeText(this@MainActivity, "Shorts counter reset to 0!", Toast.LENGTH_SHORT).show()
            }
        }

        val infoNote = TextView(this).apply {
            text = "\nAllowed Study Topics:\nPhysics, Chemistry, Maths, Biology, NCERT, JEE, NEET, UPSC, Coding, Lecture, Class, Exam, Notes, One Shot, Revision."
            textSize = 13f
            setTextColor(Color.parseColor("#8B949E"))
            setPadding(0, 48, 0, 0)
        }

        mainLayout.addView(header)
        mainLayout.addView(subHeader)
        mainLayout.addView(permBtn)
        mainLayout.addView(shortsSwitch)
        mainLayout.addView(studySwitch)
        mainLayout.addView(resetBtn)
        mainLayout.addView(infoNote)
        scrollView.addView(mainLayout)

        Handler(Looper.getMainLooper()).postDelayed({
            setContentView(scrollView)
        }, 2400)
    }
}
