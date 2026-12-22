package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** IMDb's ratings file. All rows here are made up; the real file is never read or committed. */
class ImdbRatingsTest {
    private fun file(vararg rows: String, header: String = ImdbRatings.HEADER) =
        (listOf(header) + rows).joinToString("\n").toByteArray()

    private fun convert(bytes: ByteArray, minRows: Int = 1, keep: Int = ImdbRatings.KEEP_MIN_VOTES): Pair<ImdbRatings.Result, ByteArray> {
        val out = ByteArrayOutputStream()
        val r = ImdbRatings.convert(ByteArrayInputStream(bytes), out, minRows, keep)
        return r to out.toByteArray()
    }

    private fun find(copy: ByteArray, imdbId: String) = ImdbRatings.find({ i, buf -> System.arraycopy(copy, i * 8, buf, 0, 8) }, copy.size / 8, ImdbRatings.idOf(imdbId)!!)

    @Test fun convertsAndFindsRows() {
        val (r, copy) = convert(file("tt0000001\t5.7\t2100", "tt0000002\t6.1\t5", "tt0111161\t9.3\t3012345", "tt49855692\t6.8\t1234"))
        assertTrue(r.ok)
        assertEquals(4, r.rowsRead)
        assertEquals(3, r.rowsKept) // the 5-vote row is left out
        assertEquals(24, copy.size)
        assertEquals(ImdbRatings.Row(111161, 93, 3012345), find(copy, "tt0111161"))
        assertEquals(6.8, find(copy, "tt49855692")!!.rating, 0.001)
        assertEquals(5.7, find(copy, "tt0000001")!!.rating, 0.001)
        assertNull(find(copy, "tt0000002")) // below the cut: falls back to OMDb
        assertNull(find(copy, "tt9999999"))
    }

    @Test fun refusesABadFile() {
        assertFalse(convert(file("tt1\t5.0\t100", header = "id\trating\tvotes")).first.ok)
        assertFalse(convert(file("tt2\t5.0\t100", "tt1\t5.0\t100")).first.ok) // out of order
        assertFalse(convert(file("tt1\t5.0\t100"), minRows = 2).first.ok) // too few rows
        assertFalse(convert(file("tt1\t5.0\t100", "junk", "tt3\t\\N\t4")).first.ok) // too many unreadable rows
        assertFalse(convert(ByteArray(0)).first.ok)
    }

    @Test fun windowsLineEndsAndAByteOrderMarkStillRead() {
        val text = "\uFEFF" + ImdbRatings.HEADER + "\r\ntt0000010\t7.0\t500\r\n"
        val (r, copy) = convert(text.toByteArray())
        assertTrue(r.reason, r.ok)
        assertEquals(70, find(copy, "tt0000010")!!.rating10)
    }

    @Test fun fileWinsOverASavedOmdbScore() {
        val saved = Title(1, Kind.Movie, "John Doe", 2024, emptyList(), "", "en", null, null, imdbId = "tt49855692", scores = Scores(9.0, 80, 70), imdbVotes = 12)
        val t = ImdbRatings.apply(saved, ImdbRatings.Row(49855692, 68, 1234))
        assertEquals(Scores(6.8, 80, 70), t.scores)
        assertEquals(1234, t.imdbVotes)
        assertEquals(saved, ImdbRatings.apply(saved, null))
        assertEquals(Scores(6.8, null, null), ImdbRatings.apply(saved.copy(scores = null), ImdbRatings.Row(1, 68, 1)).scores)
    }

    @Test fun idsAndStatus() {
        assertEquals(111161, ImdbRatings.idOf("tt0111161"))
        assertNull(ImdbRatings.idOf("nm0000001"))
        assertNull(ImdbRatings.idOf(null))
        assertTrue(ImdbRatings.status(null, 0, 0, 0, 0, null).contains("not downloaded yet"))
        val s = ImdbRatings.status("Dec 22, 21:40", 612345, 4_900_000, 7_300_000, 12, null)
        assertTrue(s, s.contains("612,345 titles") && s.contains("4.7 MB on the TV") && s.contains("in 12 s"))
        assertTrue(ImdbRatings.status(null, 0, 0, 0, 0, "not enough space").endsWith("Last try: not enough space"))
    }
}
