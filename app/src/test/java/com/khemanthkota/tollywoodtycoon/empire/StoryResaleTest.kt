package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class StoryResaleTest {
    @Test fun saleCreditsCashOnceAndRemovesTheRights() {
        val original = newStudioSave(8)
        val story = StoryMarketplace.slate(original.gameDay).first()
        val purchased = requireNotNull(original.acquireStory(story, original.career.cash.toLong()))
        val sold = requireNotNull(purchased.sellStory(story))
        assertFalse(story in sold.storyLibrary.owned)
        assertEquals(original.career.cash - story.fee + story.resalePrice, sold.career.cash)
        assertNull(sold.sellStory(story))
    }
}
