package com.pixeldrome.player.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Media library roots (M10) — the path math behind "the user picks the
 * folders". Candidates are MediaStore top-level dirs; [LocalMusicRepository.topLevelRoot]
 * maps a `DATA` path to exactly one of them, whatever the storage volume.
 */
class LocalLibraryTest {

    @Test
    fun topLevelRootInternalStorage() {
        assertEquals(
            "/storage/emulated/0/Music",
            LocalMusicRepository.topLevelRoot("/storage/emulated/0/Music/a.mp3"),
        )
    }

    @Test
    fun topLevelRootRollsDeepPathsUpToOneFolder() {
        assertEquals(
            "/storage/emulated/0/Music",
            LocalMusicRepository.topLevelRoot("/storage/emulated/0/Music/Albums/2024/a.flac"),
        )
    }

    @Test
    fun topLevelRootSdCard() {
        assertEquals(
            "/storage/ABCD-1234/Music",
            LocalMusicRepository.topLevelRoot("/storage/ABCD-1234/Music/a.mp3"),
        )
    }

    @Test
    fun topLevelRootFileAtVolumeRootIsTheVolume() {
        assertEquals(
            "/storage/emulated/0",
            LocalMusicRepository.topLevelRoot("/storage/emulated/0/a.mp3"),
        )
        assertEquals(
            "/storage/ABCD-1234",
            LocalMusicRepository.topLevelRoot("/storage/ABCD-1234/a.mp3"),
        )
    }

    @Test
    fun topLevelRootSelfPrimary() {
        assertEquals(
            "/storage/self/primary/Download",
            LocalMusicRepository.topLevelRoot("/storage/self/primary/Download/a.wav"),
        )
    }

    @Test
    fun topLevelRootLegacyMounts() {
        assertEquals("/sdcard/Music", LocalMusicRepository.topLevelRoot("/sdcard/Music/a.mp3"))
        assertEquals("/mnt/sdcard/Music", LocalMusicRepository.topLevelRoot("/mnt/sdcard/Music/a.mp3"))
        assertEquals(
            "/mnt/media_rw/ABCD-1234/Music",
            LocalMusicRepository.topLevelRoot("/mnt/media_rw/ABCD-1234/Music/a.mp3"),
        )
    }

    @Test
    fun emptyRootsKeepEverything() {
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Download/a.mp3", emptySet()))
    }

    @Test
    fun pickedRootsFilterTheRest() {
        val roots = setOf("/storage/emulated/0/Music")
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Sub/a.mp3", roots))
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Download/a.mp3", roots))
        // same folder name on another volume is a different root
        assertFalse(LocalMusicRepository.inLibrary("/storage/ABCD-1234/Music/a.mp3", roots))
    }

    @Test
    fun siblingFolderNamesDoNotBleedIntoEachOther() {
        val roots = setOf("/storage/emulated/0/Music")
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Music2/a.mp3", roots))
    }

    @Test
    fun systemSoundRootsAreNeverInTheLibrary() {
        assertTrue(LocalMusicRepository.isSystemSoundRoot("/storage/emulated/0/Ringtones"))
        assertTrue(LocalMusicRepository.isSystemSoundRoot("/storage/ABCD-1234/Alarms"))
        assertTrue(LocalMusicRepository.isSystemSoundRoot("/storage/emulated/0/Notifications"))
        assertFalse(LocalMusicRepository.isSystemSoundRoot("/storage/emulated/0/Music"))
        assertFalse(LocalMusicRepository.isSystemSoundRoot("/storage/emulated/0/Podcasts"))
    }

    // --- M16: nested roots — a picked folder is a subtree at any depth ---

    @Test
    fun nestedRootIsJustItsSubtree() {
        val roots = setOf("/storage/emulated/0/Music/Albums/2024")
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2024/a.flac", roots))
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2024/disk2/b.flac", roots))
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2023/c.flac", roots))
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/a.mp3", roots))
    }

    @Test
    fun rootsUnionAtAnyDepth() {
        val roots = setOf("/storage/emulated/0/Music/Albums/2024", "/storage/emulated/0/Podcasts")
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Podcasts/p.mp3", roots))
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2024/a.flac", roots))
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2023/c.flac", roots))
    }

    @Test
    fun excludeFromSplitsTheCoveringRoot() {
        // include-only roots can't say "Music except 2024" — excluding splits
        // the covering root into the branches that stay. (Files sitting DIRECTLY
        // in a split folder fall out with it: libraries are folder-shaped.)
        val children = mapOf(
            "/storage/emulated/0/Music" to listOf(
                "/storage/emulated/0/Music/Albums",
                "/storage/emulated/0/Music/Singles",
            ),
            "/storage/emulated/0/Music/Albums" to listOf(
                "/storage/emulated/0/Music/Albums/2023",
                "/storage/emulated/0/Music/Albums/2024",
            ),
        )
        val next = LocalMusicRepository.excludeFrom(
            setOf("/storage/emulated/0/Music"),
            "/storage/emulated/0/Music/Albums/2024",
        ) { children[it].orEmpty() }
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2023/a.flac", next))
        assertTrue(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Singles/s.mp3", next))
        assertFalse(LocalMusicRepository.inLibrary("/storage/emulated/0/Music/Albums/2024/b.flac", next))
    }

    @Test
    fun excludeFromDropsTheExcludedRootItself() {
        val next = LocalMusicRepository.excludeFrom(
            setOf("/storage/emulated/0/Music/Albums"),
            "/storage/emulated/0/Music/Albums",
        ) { emptyList() }
        assertTrue(next.isEmpty())
    }
}
