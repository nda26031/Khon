package com.khonsaving.feature.scan

import com.khonsaving.feature.scan.presentation.IntBox
import com.khonsaving.feature.scan.presentation.NormalizedRect
import com.khonsaving.feature.scan.presentation.QrFrameGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrFrameGeometryTest {
    private val delta = 0.001f

    private fun center(box: IntBox, w: Int, h: Int, rotation: Int, crop: IntBox = IntBox(0, 0, w, h)) =
        QrFrameGeometry.normalizedCenter(box, w, h, rotation, crop)!!

    @Test
    fun aCodeInTheMiddleOfAnUprightImageIsAtTheCenter() {
        val (x, y) = center(IntBox(280, 200, 360, 280), 640, 480, 0)
        assertEquals(0.5f, x, delta)
        assertEquals(0.5f, y, delta)
    }

    @Test
    fun aPortraitPhoneRotatesTheBufferByNinetyDegrees() {
        // Bộ đệm 640 x 480 nằm ngang, ảnh thẳng đứng là 480 x 640. Tâm ảnh thẳng đứng là (240, 320).
        val (x, y) = center(IntBox(200, 280, 280, 360), 640, 480, 90)
        assertEquals(0.5f, x, delta)
        assertEquals(0.5f, y, delta)
    }

    @Test
    fun theTopRightOfAnUprightImageMapsToTheTopRight() {
        val (x, y) = center(IntBox(440, 0, 480, 40), 640, 480, 90)
        assertTrue(x > 0.9f)
        assertTrue(y < 0.1f)
    }

    @Test
    fun everyRotationKeepsTheCenterOfTheImageAtTheCenter() {
        listOf(0, 90, 180, 270).forEach { rotation ->
            val uprightW = if (rotation % 180 == 0) 640 else 480
            val uprightH = if (rotation % 180 == 0) 480 else 640
            val box = IntBox(uprightW / 2 - 10, uprightH / 2 - 10, uprightW / 2 + 10, uprightH / 2 + 10)
            val (x, y) = center(box, 640, 480, rotation)
            assertEquals("xoay $rotation", 0.5f, x, delta)
            assertEquals("xoay $rotation", 0.5f, y, delta)
        }
    }

    @Test
    fun theVisibleCropDecidesWhatCountsAsTheWholeScreen() {
        // Vùng nhìn thấy chỉ là nửa phải của ảnh: tâm ảnh nằm ở mép trái của vùng nhìn thấy.
        val (x, _) = center(IntBox(310, 220, 330, 260), 640, 480, 0, crop = IntBox(320, 0, 640, 480))
        assertTrue(x < 0.05f)
    }

    @Test
    fun aRotatedCropIsRotatedWithTheImage() {
        val upright = QrFrameGeometry.uprightCrop(IntBox(0, 0, 320, 480), 640, 480, 90)
        assertEquals(IntBox(0, 0, 480, 320), upright)
    }

    @Test
    fun anEmptyCropGivesNoPosition() {
        assertNull(QrFrameGeometry.normalizedCenter(IntBox(0, 0, 10, 10), 640, 480, 0, IntBox(0, 0, 0, 0)))
    }

    @Test
    fun theFrameContainsItsInsideAndNotItsOutside() {
        val frame = NormalizedRect(0.2f, 0.2f, 0.8f, 0.6f)
        assertTrue(frame.contains(0.5f, 0.4f))
        assertFalse(frame.contains(0.5f, 0.9f))
        assertFalse(frame.contains(0.1f, 0.4f))
    }

    @Test
    fun expandingTheFrameAcceptsACodeJustOutsideTheEdge() {
        val frame = NormalizedRect(0.2f, 0.2f, 0.8f, 0.6f)
        assertFalse(frame.contains(0.83f, 0.4f))
        assertTrue(frame.expanded(0.1f).contains(0.83f, 0.4f))
        assertFalse(frame.expanded(0.1f).contains(0.95f, 0.4f))
    }
}
