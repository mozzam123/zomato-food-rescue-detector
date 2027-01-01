
package com.mozzam.zomatouidetector

import android.util.Log
import java.util.UUID

data class FoodRescueOffer(
    val originalPrice: String?,
    val rescuePrice: String?,
    val deliveryTime: String?
)

data class DetectionContext(
    val text: String,
    val contentDescription: String?,
    val viewId: String?,
    val className: String?,
    val eventType: Int?,
    val packageName: String?
)

data class FoodRescueCandidate(
    val id: String,
    val matchedText: String,
    val matchedKeywords: List<String>,
    val offer: FoodRescueOffer?,
    val restaurantName: String?,
    val context: DetectionContext,
    val timestamp: Long = System.currentTimeMillis()
)

object FoodRescueDetector {

    private const val TAG = "ZomatoUIDetector"
    private const val DETECTION = "[DETECTION]"

    val cancellationKeywords = listOf("an order was just cancelled")
    val claimKeywords = listOf("claim at just")
    val freshnessKeywords = listOf("freshly prepared", "safely sealed")

    fun detect(context: DetectionContext): FoodRescueCandidate? {
        val normalized = context.text.lowercase()

        val matchedCancellation = cancellationKeywords.filter { it in normalized }
        val matchedClaim = claimKeywords.filter { it in normalized }
        val matchedFreshness = freshnessKeywords.filter { it in normalized }

        if (matchedCancellation.isEmpty() || matchedClaim.isEmpty() || matchedFreshness.isEmpty()) {
            val missing = mutableListOf<String>()
            if (matchedCancellation.isEmpty()) missing.add("cancellation")
            if (matchedClaim.isEmpty()) missing.add("claim")
            if (matchedFreshness.isEmpty()) missing.add("freshness")
            Log.d(TAG, "$DETECTION No candidate — missing: ${missing.joinToString(", ")}")
            return null
        }

        val allMatched = matchedCancellation + matchedClaim + matchedFreshness
        val matchedText = context.text.takeIf { it.isNotEmpty() }
            ?: context.contentDescription ?: ""

        val priceRegex = Regex("""₹\s*([\d,]+)""")
        val prices = priceRegex.findAll(context.text)
            .map { it.groupValues[1] }
            .toList()

        val deliveryTime = Regex("""(\d+)\s*mins?""", RegexOption.IGNORE_CASE)
            .find(context.text)?.groupValues?.get(0)

        val offer = FoodRescueOffer(
            originalPrice = prices.getOrNull(0),
            rescuePrice = prices.getOrNull(1),
            deliveryTime = deliveryTime
        )

        val restaurantName = extractRestaurantName(context.text)

        val candidate = FoodRescueCandidate(
            id = UUID.randomUUID().toString(),
            matchedText = matchedText,
            matchedKeywords = allMatched,
            offer = offer,
            restaurantName = restaurantName,
            context = context
        )

        Log.d(
            TAG,
            "$DETECTION Candidate[id=${candidate.id}]: matchedText='$matchedText', keywords=$allMatched, " +
                "restaurant=$restaurantName, viewId=${context.viewId ?: "null"}, " +
                "className=${context.className ?: "null"}, eventType=${context.eventType ?: "null"}"
        )

        return candidate
    }

    private fun extractRestaurantName(text: String): String? {
        val skipPatterns = listOf(
            "Close sheet", "Add item", "Customisation", "Required",
            "Select any", "Highly reordered", "View", "Claim"
        )
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { !it.startsWith("₹") }
            .filter { !it.matches(Regex("^[\\d\\s.,₹]+$")) }
            .filter { !skipPatterns.any { it.contains(it, ignoreCase = true) } }
            .filter { it.length > 2 }
            .firstOrNull()
    }
}
