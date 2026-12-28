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
}
