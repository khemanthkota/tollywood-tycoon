package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudioIdentityModuleTest {
    @Test fun editorNormalizesSpacingAndKeepsTheSelectedBrand() {
        val identity = StudioIdentity.fromEditor(
            "  నీలి Pictures  ", "  Stories for\neveryone  ", StudioPalette.OCEAN, StudioEmblem.SPOTLIGHT
        )
        assertEquals(
            StudioIdentity("నీలి Pictures", "Stories for everyone", StudioPalette.OCEAN, StudioEmblem.SPOTLIGHT), identity
        )
    }

    @Test fun incompleteOrOversizedIdentityCannotBeApplied() {
        val palette = StudioPalette.GOLD
        val emblem = StudioEmblem.REEL
        assertNull(StudioIdentity.fromEditor("  \n ", "Tagline", palette, emblem))
        assertNull(StudioIdentity.fromEditor("A".repeat(StudioIdentity.MAX_NAME_LENGTH + 1), "", palette, emblem))
        assertNull(StudioIdentity.fromEditor("Valid studio", "A".repeat(StudioIdentity.MAX_TAGLINE_LENGTH + 1), palette, emblem))
        assertEquals(
            StudioIdentity(StudioIdentity.DEFAULT_NAME),
            StudioIdentity.fromEditor(StudioIdentity.DEFAULT_NAME, "", palette, emblem)
        )
    }
}
