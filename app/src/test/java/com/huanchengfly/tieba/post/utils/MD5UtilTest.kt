package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Phase 674: MD5 is the signing primitive for every
 * classic-stack request (sorted key=value pairs plus
 * the "tiebaclient!!!" salt, uppercase hex). These
 * vectors pin the exact output so a refactor cannot
 * silently change signatures.
 */
class MD5UtilTest {

    @Test
    fun emptyString() {
        assertEquals(
            "D41D8CD98F00B204E9800998ECF8427E",
            MD5Util.toMd5("")
        )
    }

    @Test
    fun knownVector() {
        assertEquals(
            "900150983CD24FB0D6963F7D28E17F72",
            MD5Util.toMd5("abc")
        )
    }

    @Test
    fun outputIsUppercaseHex() {
        val md5 = MD5Util.toMd5("TiebaHylite")
        assertEquals(md5, md5?.uppercase())
        assertEquals(32, md5?.length)
    }

    @Test
    fun nullInputReturnsNull() {
        assertNull(MD5Util.toMd5(null as String?))
        assertNull(MD5Util.toMd5(null as ByteArray?))
    }

    @Test
    fun byteArrayMatchesString() {
        assertEquals(
            MD5Util.toMd5("abc"),
            MD5Util.toMd5("abc".toByteArray(Charsets.UTF_8))
        )
    }

    /**
     * The material-ranking sign formula (phase 645):
     * params sorted by key, joined as key=value with
     * no separator, salt appended, MD5 uppercase.
     */
    @Test
    fun signFormulaVector() {
        val params = listOf("b" to "2", "a" to "1")
        val sign = params.sortedBy { it.first }
            .joinToString("") { "${it.first}=${it.second}" }
            .plus("tiebaclient!!!")
            .let { MD5Util.toMd5(it) }
        assertEquals("42961B9881C2D7CB297E9498F9767789", sign)
    }

    @Test
    fun signFormulaSingleParam() {
        val sign = MD5Util.toMd5(
            "tab_code=forum_like_num" + "tiebaclient!!!"
        )
        assertEquals("BC67919CD94AE6C3931CE0D6C5823092", sign)
    }
}
