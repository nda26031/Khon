package com.khonsaving.feature.bank.presentation

import androidx.annotation.DrawableRes
import com.khonsaving.R

/**
 * Logo của từng ngân hàng và ví trong danh mục. Chỉ thuộc tầng giao diện vì là tài nguyên Android.
 * Logo tròn lấy từ VietQR. App thêm từ máy không có logo nên dùng chữ viết tắt thay thế.
 */
@DrawableRes
internal fun bankLogoOf(appId: String): Int? = when (appId) {
    "MB" -> R.drawable.bank_mb
    "BIDV" -> R.drawable.bank_bidv
    "VCB" -> R.drawable.bank_vcb
    "CTG" -> R.drawable.bank_ctg
    "TCB" -> R.drawable.bank_tcb
    "ACB" -> R.drawable.bank_acb
    "VIB" -> R.drawable.bank_vib
    "VPB" -> R.drawable.bank_vpb
    "TPB" -> R.drawable.bank_tpb
    "STB" -> R.drawable.bank_stb
    "HDB" -> R.drawable.bank_hdb
    "MSB" -> R.drawable.bank_msb
    "OCB" -> R.drawable.bank_ocb
    "SHB" -> R.drawable.bank_shb
    "SSB" -> R.drawable.bank_ssb
    "LPB" -> R.drawable.bank_lpb
    "AGR" -> R.drawable.bank_agr
    "PGB" -> R.drawable.bank_pgb
    "VAB" -> R.drawable.bank_vab
    "TIMO" -> R.drawable.bank_timo
    "CAKE" -> R.drawable.bank_cake
    "MOMO" -> R.drawable.bank_momo
    "ZALOPAY" -> R.drawable.bank_zalopay
    "VIETTELPAY" -> R.drawable.bank_viettelpay
    else -> null
}
