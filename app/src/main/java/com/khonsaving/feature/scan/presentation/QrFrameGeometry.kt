package com.khonsaving.feature.scan.presentation

import kotlin.math.max
import kotlin.math.min

/** Hình chữ nhật theo điểm ảnh. */
internal data class IntBox(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/** Hình chữ nhật theo tỉ lệ 0..1 của vùng nhìn thấy trên màn hình. */
internal data class NormalizedRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float): Boolean = x in left..right && y in top..bottom

    /** Nới đều bốn phía theo tỉ lệ chiều rộng và chiều cao của chính hình, để mã sát mép khung vẫn tính là trong khung. */
    fun expanded(ratio: Float): NormalizedRect {
        val dx = (right - left) * ratio
        val dy = (bottom - top) * ratio
        return NormalizedRect(left - dx, top - dy, right + dx, bottom + dy)
    }
}

/**
 * Hình học để biết một mã QR trong khung hình camera có nằm trong khung ngắm trên màn hình không.
 * Khung hình phân tích được cắt theo đúng vùng xem trước (ViewPort), nên vị trí tương đối của mã trong vùng cắt
 * cũng chính là vị trí tương đối của nó trên màn hình xem trước.
 */
internal object QrFrameGeometry {
    private fun rotate(x: Int, y: Int, width: Int, height: Int, degrees: Int): Pair<Int, Int> =
        when (((degrees % 360) + 360) % 360) {
            90 -> (height - y) to x
            180 -> (width - x) to (height - y)
            270 -> y to (width - x)
            else -> x to y
        }

    /** Đưa vùng cắt từ toạ độ bộ đệm ảnh sang toạ độ ảnh đã xoay thẳng đứng (cùng hệ toạ độ với hộp mã của ML Kit). */
    fun uprightCrop(crop: IntBox, bufferWidth: Int, bufferHeight: Int, rotationDegrees: Int): IntBox {
        val a = rotate(crop.left, crop.top, bufferWidth, bufferHeight, rotationDegrees)
        val b = rotate(crop.right, crop.bottom, bufferWidth, bufferHeight, rotationDegrees)
        return IntBox(min(a.first, b.first), min(a.second, b.second), max(a.first, b.first), max(a.second, b.second))
    }

    /**
     * Tâm của [box] (toạ độ ảnh thẳng đứng) theo tỉ lệ 0..1 trong vùng nhìn thấy [crop] (toạ độ bộ đệm ảnh);
     * `null` khi vùng cắt rỗng.
     */
    fun normalizedCenter(
        box: IntBox,
        bufferWidth: Int,
        bufferHeight: Int,
        rotationDegrees: Int,
        crop: IntBox,
    ): Pair<Float, Float>? {
        val visible = uprightCrop(crop, bufferWidth, bufferHeight, rotationDegrees)
        if (visible.width <= 0 || visible.height <= 0) return null
        val centerX = (box.left + box.right) / 2f
        val centerY = (box.top + box.bottom) / 2f
        return (centerX - visible.left) / visible.width to (centerY - visible.top) / visible.height
    }
}
