package com.voidwalls.app

import com.voidwalls.app.data.prefs.StashCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StashSyncTest {
    @Test
    fun `export and re-import json deduplicates and preserves order`() {
        val json = StashCodec.exportJson(listOf("wall-1", "wall-2", "wall-1"))
        val result = StashCodec.importAndMerge(json, listOf("wall-2", "wall-9"))

        assertTrue(result.success)
        assertEquals(1, result.importedCount)
        assertEquals(listOf("wall-2", "wall-9", "wall-1"), result.mergedIds)
    }

    @Test
    fun `export and re-import compact base64 token matches web format`() {
        val token = StashCodec.exportBase64(listOf("wall-10", "wall-20"))
        val result = StashCodec.importAndMerge(token, emptyList())

        assertTrue(result.success)
        assertEquals(2, result.importedCount)
        assertEquals(listOf("wall-10", "wall-20"), result.mergedIds)
    }

    @Test
    fun `malformed stash payload fails cleanly without throwing`() {
        val empty = StashCodec.importAndMerge("   ", listOf("wall-1"))
        val badJson = StashCodec.importAndMerge("{\"foo\": 123}", listOf("wall-1"))

        assertFalse(empty.success)
        assertFalse(badJson.success)
        assertEquals(listOf("wall-1"), badJson.mergedIds)
    }
}
