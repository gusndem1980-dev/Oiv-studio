package com.example.rpf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RpfTargetPathTest {
    @Test
    fun normalizesSeparatorsAndDuplicateSlashes() {
        assertEquals("common/data/timecycle/w_clear.xml",
            RpfTargetPath.normalizeRelativePath("common\\\\data//timecycle/w_clear.xml"))
    }

    @Test
    fun buildsNestedArchiveChainForOpenIv() {
        assertEquals(
            "androidf.rpf|levels\\\\gta5\\\\props\\\\vegetation\\\\v_bush.rpf",
            RpfTargetPath.buildOivArchivePath(
                "androidf.rpf",
                listOf("levels/gta5/props/vegetation/v_bush.rpf")
            )
        )
    }

    @Test
    fun buildsTargetWithoutRepeatingArchiveName() {
        assertEquals("common\\\\data\\\\timecycle\\\\w_clear.xml",
            RpfTargetPath.buildTargetPath("common/data/timecycle/w_clear.xml"))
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
