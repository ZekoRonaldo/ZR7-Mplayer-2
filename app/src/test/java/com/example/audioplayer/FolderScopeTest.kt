package com.example.audioplayer

import com.example.audioplayer.data.FolderScope
import com.example.audioplayer.data.ScopedFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The query a folder scan runs, on both sides of the Android 10 line, and what counts as inside a
 * chosen folder.
 *
 * These are the tests that would have caught the folder picker doing nothing. A chosen folder used
 * to turn into the whole-device query whenever its path came back empty, which is what picking
 * "Internal storage" gives, and on Android 9 and older it turned into no query at all.
 */
class FolderScopeTest {

    private val whatsApp = ScopedFolder("primary", "Music/WhatsApp Audio")

    @Test
    fun `a folder on Android 10 filters by volume and relative path`() {
        val query = FolderScope.queryFor(whatsApp, sdk = 34)
        assertTrue(query.selection.contains("volume_name = ?"))
        assertTrue(query.selection.contains("relative_path LIKE ?"))
        assertEquals(
            listOf("external_primary", "Music/WhatsApp Audio/%"),
            query.selectionArgs.toList()
        )
    }

    @Test
    fun `a volume root on Android 10 filters by volume and not by nothing`() {
        val query = FolderScope.queryFor(ScopedFolder("primary", ""), sdk = 34)
        assertTrue(query.selection.contains("volume_name = ?"))
        assertFalse(query.selection.contains("relative_path"))
        assertEquals(listOf("external_primary"), query.selectionArgs.toList())
    }

    @Test
    fun `a folder on Android 9 filters by the data column`() {
        val query = FolderScope.queryFor(whatsApp, sdk = 28)
        assertTrue(query.selection.contains("_data LIKE ?"))
        assertEquals(
            listOf("/storage/emulated/0/Music/WhatsApp Audio/%"),
            query.selectionArgs.toList()
        )
    }

    @Test
    fun `a volume root on Android 9 filters by the volume folder`() {
        val query = FolderScope.queryFor(ScopedFolder("primary", ""), sdk = 28)
        assertEquals(listOf("/storage/emulated/0/%"), query.selectionArgs.toList())
    }

    @Test
    fun `a card keeps its own volume on both paths`() {
        val card = ScopedFolder("1A2B-3C4D", "Music")
        assertEquals(
            listOf("1A2B-3C4D", "Music/%"),
            FolderScope.queryFor(card, sdk = 34).selectionArgs.toList()
        )
        assertEquals(
            listOf("/storage/1A2B-3C4D/Music/%"),
            FolderScope.queryFor(card, sdk = 28).selectionArgs.toList()
        )
    }

    @Test
    fun `a chosen folder never becomes an unfiltered query`() {
        val folders = listOf(
            ScopedFolder("primary", ""),
            ScopedFolder("primary", "Music"),
            ScopedFolder("1A2B-3C4D", "Music/WhatsApp Audio")
        )
        for (sdk in listOf(21, 28, 29, 33, 34)) {
            for (folder in folders) {
                val query = FolderScope.queryFor(folder, sdk)
                val restricted = query.selection.contains("volume_name = ?") ||
                    query.selection.contains("_data LIKE ?")
                assertTrue(restricted, "sdk $sdk, folder $folder built ${query.selection}")
                assertTrue(query.selectionArgs.isNotEmpty(), "sdk $sdk, folder $folder had no arguments")
            }
        }
    }

    @Test
    fun `wildcards in a folder name are escaped`() {
        val query = FolderScope.queryFor(ScopedFolder("primary", "100% Hits_live"), sdk = 34)
        assertEquals(
            listOf("external_primary", "100\\% Hits\\_live/%"),
            query.selectionArgs.toList()
        )
        assertTrue(query.selection.contains("ESCAPE"))
    }

    @Test
    fun `a tree id becomes a volume and a path`() {
        assertEquals(
            ScopedFolder("primary", "Music/WhatsApp Audio"),
            FolderScope.parse("primary:Music/WhatsApp Audio")
        )
        assertEquals(ScopedFolder("primary", ""), FolderScope.parse("primary:"))
        assertNull(FolderScope.parse("nonsense"))
    }

    @Test
    fun `a track is inside a chosen folder only when its path starts there`() {
        val chosen = listOf(whatsApp)
        assertTrue(FolderScope.contains(chosen, "external_primary", "Music/WhatsApp Audio/Voice 001.m4a"))
        assertFalse(FolderScope.contains(chosen, "external_primary", "Music/WhatsApp Audio Backup/x.m4a"))
        assertFalse(FolderScope.contains(chosen, "external_primary", "Music/Other/x.mp3"))
        assertFalse(FolderScope.contains(chosen, "1A2B-3C4D", "Music/WhatsApp Audio/x.m4a"))
    }

    @Test
    fun `a chosen volume root keeps every track on that volume`() {
        val chosen = listOf(ScopedFolder("primary", ""))
        assertTrue(FolderScope.contains(chosen, "external_primary", "Anything/Here/x.mp3"))
        assertFalse(FolderScope.contains(chosen, "1A2B-3C4D", "Anything/Here/x.mp3"))
    }

    @Test
    fun `a track stored before its folder was recorded is outside every folder`() {
        assertFalse(FolderScope.contains(listOf(whatsApp), "", ""))
    }

    @Test
    fun `with no folders chosen every track is inside`() {
        assertTrue(FolderScope.contains(emptyList(), "external_primary", "Music/x.mp3"))
    }
}
