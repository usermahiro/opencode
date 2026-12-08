package com.celoext

import com.celoext.runtime.TermuxIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TermuxIndexTest {
    private val sample = """
Package: ripgrep
Version: 16.0.0
Depends: libc++, pcre2
Filename: ./pool/main/r/ripgrep/ripgrep_16.0.0_aarch64.deb
Size: 1100000
SHA256: ABCDEF0123

Package: broken-no-sha
Version: 1
Filename: pool/main/b/broken/broken_1_aarch64.deb

Package: pcre2
Version: 10.45
Filename: pool/main/p/pcre2/pcre2_10.45_aarch64.deb
SHA256: 0011aa
""".trimIndent()

    @Test fun parsesNeededFields() {
        val r = TermuxIndex.parse(sample)["ripgrep"]!!
        assertEquals("16.0.0", r.version)
        assertEquals("pool/main/r/ripgrep/ripgrep_16.0.0_aarch64.deb", r.path)
        assertEquals("abcdef0123", r.sha256)
    }

    @Test fun skipsIncompleteStanzas() {
        val index = TermuxIndex.parse(sample)
        assertNull(index["broken-no-sha"])
        assertEquals(2, index.size)
    }
}
