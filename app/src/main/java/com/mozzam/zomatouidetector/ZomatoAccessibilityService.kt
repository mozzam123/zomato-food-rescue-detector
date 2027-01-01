
package com.mozzam.zomatouidetector

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ZomatoAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "ZomatoUIDetector"

        private const val SERVICE = "[SERVICE]"
        private const val SCREEN = "[SCREEN]"
        private const val DETECTION = "[DETECTION]"
        private const val FOOD_RESCUE = "[FOOD RESCUE]"

        private const val ZOMATO_PACKAGE = "com.application.zomato"
        private const val TEST_PACKAGE = "com.mozzam.zomatouidetector"

        private const val TEST_MODE_ENABLED = true

        // When true, dumps the full extracted screen text to Logcat.
        private const val DEBUG_DUMP_FULL_TEXT = true

        // Notification channel
        private const val NOTIFICATION_CHANNEL_ID = "zomato_food_rescue"
        private const val NOTIFICATION_CHANNEL_NAME = "Zomato Food Rescue"
    }

    // Tracks the last processed screen text to skip duplicate events.
    private var lastScreenText: String? = null

    // Tracks seen offer fingerprints to prevent duplicate offer reporting.
    private val seenFingerprints = mutableSetOf<String>()

    override fun onServiceConnected() {
        super.onServiceConnected()

        Log.d(TAG, "$SERVICE Accessibility service connected")
        Log.d(
            TAG,
            "$SERVICE Test mode: ${if (TEST_MODE_ENABLED) "ENABLED" else "DISABLED"}"
        )

        createNotificationChannel()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return

        val isZomato = packageName == ZOMATO_PACKAGE
        val isTestApp = TEST_MODE_ENABLED && packageName == TEST_PACKAGE

        if (!isZomato && !isTestApp) return

        val rootNode = rootInActiveWindow ?: return

        val extractedTexts = mutableListOf<String>()
        extractText(rootNode, extractedTexts)

        val screenText = extractedTexts.joinToString("\n")

        if (screenText.isBlank()) return

        // Skip if the screen content hasn't changed since the last event.
        if (screenText == lastScreenText) return
        lastScreenText = screenText

        Log.d(TAG, "$SCREEN Event received: $packageName")
        Log.d(TAG, "$SCREEN App: $packageName")
        Log.d(TAG, "$SCREEN Text nodes: ${extractedTexts.size}")

        if (DEBUG_DUMP_FULL_TEXT) {
            Log.d(TAG, "$SCREEN Full text:\n$screenText")
        }

        Log.d(TAG, "$DETECTION Checking screen content...")

        val context = DetectionContext(
            text = screenText,
            contentDescription = rootNode.contentDescription?.toString()
                ?.takeIf { it.isNotBlank() },
            viewId = rootNode.viewIdResourceName,
            className = rootNode.className?.toString(),
            eventType = event.eventType,
            packageName = packageName
        )

        val candidate = FoodRescueDetector.detect(context)

        if (candidate != null) {
            val fp = fingerprint(candidate)
            if (seenFingerprints.contains(fp)) {
                Log.d(
                    TAG,
                    "$DETECTION Duplicate offer skipped — fingerprint='$fp'"
                )
            } else {
                seenFingerprints.add(fp)
                Log.d(
                    TAG,
                    "$FOOD_RESCUE New detection[id=${candidate.id}] — " +
                        "matchedText='${candidate.matchedText}', " +
                        "keywords=${candidate.matchedKeywords}, " +
                        "restaurant=${candidate.restaurantName ?: "unknown"}, " +
                        "viewId=${candidate.context.viewId ?: "null"}, " +
                        "className=${candidate.context.className ?: "null"}, " +
                        "eventType=${candidate.context.eventType ?: "null"}, " +
                        "timestamp=${candidate.timestamp}"
                )
                showOfferNotification(candidate)
                if (candidate.offer != null) {
                    Log.d(TAG, "$FOOD_RESCUE Original price: ${candidate.offer?.originalPrice}")
                    Log.d(TAG, "$FOOD_RESCUE Rescue price: ${candidate.offer?.rescuePrice}")
                    Log.d(TAG, "$FOOD_RESCUE Delivery time: ${candidate.offer?.deliveryTime}")
                }
            }
        } else {
            Log.d(TAG, "$DETECTION No Food Rescue candidate found")
        }
    }

    private fun fingerprint(candidate: FoodRescueCandidate): String {
        return buildString {
            append(candidate.matchedText)
            append("|")
            append(candidate.context.viewId ?: "")
            append("|")
            append(candidate.context.className ?: "")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for new Food Rescue offers on Zomato"
            }
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showOfferNotification(candidate: FoodRescueCandidate) {
        // Persistent counter: increments once per unique offer detected.
        // Stored in SharedPreferences so it survives app restarts and device reboots.
        val prefs = getSharedPreferences("zomato_detector", Context.MODE_PRIVATE)
        val count = prefs.getInt("offer_count", 0) + 1
        prefs.edit().putInt("offer_count", count).apply()
        Log.d(TAG, "$FOOD_RESCUE Total detections so far: $count")

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val offerText = candidate.offer?.let {
            "₹${it.originalPrice ?: "?"} → ₹${it.rescuePrice ?: "?"}, " +
                "${it.deliveryTime ?: "?"} mins"
        } ?: "New offer"

        val notification = Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_notification_overlay)
            .setContentTitle("Food Rescue Offer Detected!")
            .setContentText("${candidate.restaurantName ?: "Zomato"}: $offerText")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(candidate.id.hashCode(), notification)
    }

    private fun extractText(
        node: AccessibilityNodeInfo,
        extractedTexts: MutableList<String>
    ) {
        node.text?.toString()
            ?.takeIf { it.isNotBlank() }
            ?.let { extractedTexts.add(it) }

        node.contentDescription?.toString()
            ?.takeIf { it.isNotBlank() }
            ?.let { extractedTexts.add(it) }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let {
                extractText(it, extractedTexts)
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "$SERVICE Accessibility service interrupted")
    }
}
