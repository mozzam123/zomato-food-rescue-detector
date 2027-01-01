
package com.mozzam.zomatouidetector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodRescueDetectorTest {

    private fun baseContext(text: String): DetectionContext {
        return DetectionContext(
            text = text,
            contentDescription = null,
            viewId = null,
            className = null,
            eventType = null,
            packageName = "com.application.zomato"
        )
    }

    @Test
    fun `detects candidate when all three keyword categories are present`() {
        val ctx = baseContext(
            "an order was just cancelled. claim at just ₹322 ₹175. freshly prepared safely sealed."
        )
        val candidate = FoodRescueDetector.detect(ctx)

        assertNotNull(candidate)
        assertTrue(candidate.matchedKeywords.isNotEmpty())
    }

    @Test
    fun `returns null when cancellation keyword is missing`() {
        val ctx = baseContext("claim at just ₹322. freshly prepared safely sealed.")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `returns null when claim keyword is missing`() {
        val ctx = baseContext("an order was just cancelled. freshly prepared safely sealed.")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `returns null when freshness keyword is missing`() {
        val ctx = baseContext("an order was just cancelled. claim at just ₹322.")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `returns null for unrelated Zomato content`() {
        val ctx = baseContext("order delivered. track your order. restaurant menu.")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `returns null for empty text`() {
        val ctx = baseContext("")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `returns null for blank text`() {
        val ctx = baseContext("   ")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `partial text returns null`() {
        val ctx = baseContext("an order was just cancelled")
        assertNull(FoodRescueDetector.detect(ctx))
    }

    @Test
    fun `uses content description when text is empty`() {
        val ctx = DetectionContext(
            text = "",
            contentDescription = "an order was just cancelled. claim at just ₹100. freshly prepared safely sealed.",
            viewId = null,
            className = null,
            eventType = null,
            packageName = "com.application.zomato"
        )
        val candidate = FoodRescueDetector.detect(ctx)

        assertNotNull(candidate)
        assertEquals(
            "an order was just cancelled. claim at just ₹100. freshly prepared safely sealed.",
            candidate.matchedText
        )
    }

    @Test
    fun `captures prices in offer`() {
        val ctx = baseContext(
            "an order was just cancelled. claim at just ₹322 ₹175. freshly prepared safely sealed."
        )
        val candidate = FoodRescueDetector.detect(ctx)

        assertNotNull(candidate)
        assertEquals("322", candidate.offer?.originalPrice)
        assertEquals("175", candidate.offer?.rescuePrice)
    }

    @Test
    fun `captures delivery time`() {
        val ctx = baseContext(
            "an order was just cancelled. claim at just ₹322 ₹175. freshly prepared safely sealed. 7 mins"
        )
        val candidate = FoodRescueDetector.detect(ctx)

        assertNotNull(candidate)
        assertEquals("7 mins", candidate.offer?.deliveryTime)
    }

    @Test
    fun `different event types are recorded in context`() {
        val ctx1 = baseContext(
            "an order was just cancelled. claim at just ₹322. freshly prepared safely sealed."
        ).copy(eventType = 1)
        val ctx2 = baseContext(
            "an order was just cancelled. claim at just ₹322. freshly prepared safely sealed."
        ).copy(eventType = 4096)

        val c1 = FoodRescueDetector.detect(ctx1)!!
        val c2 = FoodRescueDetector.detect(ctx2)!!

        assertEquals(1, c1.context.eventType)
        assertEquals(4096, c2.context.eventType)
    }

    @Test
    fun `same context produces identical fingerprint`() {
        val ctx = baseContext(
            "an order was just cancelled. claim at just ₹322. freshly prepared safely sealed."
        )
        val c1 = FoodRescueDetector.detect(ctx)!!
        val c2 = FoodRescueDetector.detect(ctx)!!

        val fp = { c: FoodRescueCandidate ->
            buildString {
                append(c.matchedText)
                append("|")
                append(c.context.viewId ?: "")
                append("|")
                append(c.context.className ?: "")
            }
        }

        assertEquals(fp(c1), fp(c2))
    }

    @Test
    fun `multiple distinct offers produce distinct candidates`() {
        val ctx1 = baseContext(
            "an order was just cancelled. claim at just ₹322 ₹175. freshly prepared safely sealed. 7 mins"
        )
        val ctx2 = baseContext(
            "an order was just cancelled. claim at just ₹450 ₹200. freshly prepared safely sealed. 10 mins"
        )

        val c1 = FoodRescueDetector.detect(ctx1)!!
        val c2 = FoodRescueDetector.detect(ctx2)!!

        assertNotEquals(c1.matchedText, c2.matchedText)
        assertEquals("322", c1.offer?.originalPrice)
        assertEquals("450", c2.offer?.originalPrice)
    }
}
