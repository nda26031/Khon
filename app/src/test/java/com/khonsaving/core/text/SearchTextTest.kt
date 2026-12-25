package com.khonsaving.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun ignoresCaseAndVietnameseDiacritics() {
        assertEquals("dau tu", "Đầu Tư".searchKey())
        assertEquals("dau tu", "dau tu".searchKey())
        assertEquals("ngan hang a chau", "NGÂN HÀNG Á CHÂU".searchKey())
    }

    @Test
    fun treatsComposedAndDecomposedLettersTheSame() {
        val composed = "Ngân hàng"
        val decomposed = java.text.Normalizer.normalize(composed, java.text.Normalizer.Form.NFD)

        assertEquals(composed.searchKey(), decomposed.searchKey())
    }

    @Test
    fun trimsAndCollapsesSpaces() {
        assertEquals("viet com bank", "  Viet   Com  Bank ".searchKey())
    }

    @Test
    fun aPartialQueryMatchesInsideAName() {
        assertTrue("vi" in "Vietcombank".searchKey())
        assertTrue("tin" in "VietinBank".searchKey())
    }
}
