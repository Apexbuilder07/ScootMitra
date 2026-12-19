package com.scootmitra.app

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.*

class MainActivity : Activity(), LocationListener {

    private lateinit var locationManager: LocationManager
    private lateinit var speedText: TextView
    private lateinit var rangeText: TextView
    private lateinit var mileageText: TextView
    private lateinit var fuelLeftText: TextView

    private val prefsName = "ScootMitraPrefs"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)

        // Root FrameLayout to hold Intro + Dashboard
        val frameRoot = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B0F19"))
        }

        // --- 1. MAIN DASHBOARD ---
        val dashboardScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0F19"))
            visibility = View.GONE
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "ScootMitra"
            textSize = 28f
            setTextColor(Color.parseColor("#38BDF8"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subTitle = TextView(this).apply {
            text = "Smart Fuel & Speed Dashboard"
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 8, 0, 40)
            gravity = Gravity.CENTER
        }

        speedText = TextView(this).apply {
            text = "0 km/h"
            textSize = 48f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(32, 48, 32, 48)
        }

        val gpsBtn = Button(this).apply {
            text = "Start Live GPS Speed"
            setBackgroundColor(Color.parseColor("#0284C7"))
            setTextColor(Color.WHITE)
            setOnClickListener { startGps() }
        }

        rangeText = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.parseColor("#4ADE80"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 40, 0, 8)
            gravity = Gravity.CENTER
        }

        mileageText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#E2E8F0"))
            gravity = Gravity.CENTER
        }

        fuelLeftText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#FACC15"))
            setPadding(0, 8, 0, 32)
            gravity = Gravity.CENTER
        }

        val odoInput = EditText(this).apply {
            hint = "Current Odometer (km) e.g. 10180"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
        }

        val litresInput = EditText(this).apply {
            hint = "Petrol Added (Litres) e.g. 3.5"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
        }

        val saveBtn = Button(this).apply {
            text = "Save Fuel Entry & Calculate"
            setBackgroundColor(Color.parseColor("#16A34A"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val newOdo = odoInput.text.toString().toFloatOrNull()
                val litres = litresInput.text.toString().toFloatOrNull()

                if (newOdo == null || litres == null || litres <= 0f) {
                    Toast.makeText(this@MainActivity, "Sahi odometer aur litres daalo", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val lastOdo = prefs.getFloat("last_odo", 0f)
                val lastLitres = prefs.getFloat("last_litres", 0f)

                val editor = prefs.edit()
                if (lastOdo > 0f && newOdo > lastOdo && lastLitres > 0f) {
                    val dist = newOdo - lastOdo
                    val newMileage = dist / lastLitres
                    editor.putFloat("mileage", newMileage)
                }

                editor.putFloat("last_odo", newOdo)
                editor.putFloat("last_litres", litres)
                editor.apply()

                odoInput.text.clear()
                litresInput.text.clear()
                updateStats()
                Toast.makeText(this@MainActivity, "Saved!", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(subTitle)
        layout.addView(speedText, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        layout.addView(gpsBtn)
        layout.addView(rangeText)
        layout.addView(mileageText)
        layout.addView(fuelLeftText)
        layout.addView(odoInput)
        layout.addView(litresInput)
        layout.addView(saveBtn)
        dashboardScroll.addView(layout)

        // --- 2. INTRO SPLASH (3.5 SECONDS) ---
        val splashLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B0F19"))
        }

        val introAppName = TextView(this).apply {
            text = "ScootMitra"
            textSize = 36f
            setTextColor(Color.parseColor("#38BDF8"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
        }

        val scootyBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 16, 24, 16)
        }

        val nameTag = TextView(this).apply {
            text = "Built by Shubham"
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.parseColor("#0284C7"))
            setPadding(28, 12, 28, 12)
        }

        val scootyIcon = TextView(this).apply {
            text = "🛵"
            textSize = 64f
            setPadding(16, 0, 0, 0)
        }

        scootyBanner.addView(nameTag)
        scootyBanner.addView(scootyIcon)

        val roadLine = View(this).apply {
            setBackgroundColor(Color.parseColor("#334155"))
        }

        splashLayout.addView(introAppName)
        splashLayout.addView(scootyBanner)
        splashLayout.addView(roadLine, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 6))

        frameRoot.addView(dashboardScroll)
        frameRoot.addView(splashLayout)
        setContentView(frameRoot)

        // Run Scooty Animation (~3.5 seconds total)
        val screenWidth = resources.displayMetrics.widthPixels.toFloat()
        scootyBanner.translationX = -screenWidth

        val enterAnim = ObjectAnimator.ofFloat(scootyBanner, "translationX", -screenWidth, 0f).apply {
            duration = 1400L
            interpolator = DecelerateInterpolator()
        }

        val zoomOutAnim = ObjectAnimator.ofFloat(scootyBanner, "translationX", 0f, screenWidth * 1.2f).apply {
            duration = 1000L
            startDelay = 1100L // 1.1s pause in center
            interpolator = AccelerateInterpolator()
        }

        AnimatorSet().apply {
            playSequentially(enterAnim, zoomOutAnim)
            start()
        }

        Handler(Looper.getMainLooper()).postDelayed({
            splashLayout.visibility = View.GONE
            dashboardScroll.visibility = View.VISIBLE
        }, 3500L)

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        updateStats()
    }

    private fun updateStats() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val mileage = prefs.getFloat("mileage", 45f)
        val litres = prefs.getFloat("last_litres", 0f)
        val estimatedRange = litres * mileage

        rangeText.text = "Estimated Range: %.1f km".format(estimatedRange)
        mileageText.text = "Avg Mileage: %.1f km/L".format(mileage)
        fuelLeftText.text = "Last Added Fuel: %.2f L".format(litres)
    }

    private fun startGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)
            return
        }
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, this)
            Toast.makeText(this, "GPS ON — khule aasman mein speed dikhegi", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "GPS start nahi hua: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onLocationChanged(location: Location) {
        val speedKmh = (location.speed * 3.6).toInt()
        speedText.text = "$speedKmh km/h"
    }
}
