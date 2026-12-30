package com.example.rpf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RpfTargetPathTest {
    @Test
    fun normalizesSeparatorsAndDuplicateSlashes() {
        assertEquals("common/data/timecycle/w_clear.xml",
            RpfTargetPath.normalizeRelativePath("common\\data//timecycle/w_clear.xml"))
    }

    @Test
    fun buildsNestedArchiveChainForOpenIv() {
        assertEquals(
            "androidf.rpf|levels\\gta5\\props\\vegetation\\v_bush.rpf",
            RpfTargetPath.buildOivArchivePath(
                "androidf.rpf",
                listOf("levels/gta5/props/vegetation/v_bush.rpf")
            )
        )
    }

    @Test
    fun buildsTargetWithoutRepeatingArchiveName() {
        assertEquals("common\\data\\timecycle\\w_clear.xml",
            RpfTargetPath.buildTargetPath("common/data/timecycle/w_clear.xml"))
    }

    @Test
    fun suggestsRootArchivePathWithoutGuessingDlcFolder() {
        assertEquals("update\\update.rpf", RpfTargetPath.suggestRootArchivePath("update.rpf"))
        assertEquals("androidf.rpf", RpfTargetPath.suggestRootArchivePath("androidf.rpf"))
        assertEquals("dlc.rpf", RpfTargetPath.suggestRootArchivePath("dlc.rpf"))
    }

    @Test
    fun singleImportedFileUsesSelectedExactDestination() {
        assertEquals("common\\data\\renamed.xml",
            RpfTargetPath.resolveImportedTarget("source.xml", "", "common\\data\\renamed.xml", false))
        assertEquals("source.xml", RpfTargetPath.resolveImportedTarget("source.xml", "", "", false))
    }

    @Test
    fun batchAppendsRelativePathToSelectedDirectory() {
        assertEquals("common\\data\\sub\\source.xml",
            RpfTargetPath.resolveImportedTarget("sub\\source.xml", "common\\data", "ignored.xml", true))
        assertEquals("source.xml", RpfTargetPath.resolveImportedTarget("source.xml", "", "ignored.xml", true))
    }

    @Test
    fun rejectsPathTraversal() {
        assertThrows(IllegalArgumentException::class.java) {
            RpfTargetPath.normalizeRelativePath("common/../../outside.xml")
        }
    }

    @Test
    fun rejectsAbsolutePaths() {
        assertThrows(IllegalArgumentException::class.java) {
            RpfTargetPath.normalizeRelativePath("/common/data/file.xml")
        }
    }
}
