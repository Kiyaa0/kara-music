package com.kana.settings

enum class EqEngineMode {
    GRAPHIC_10,
    PARAMETRIC_8
}

enum class EqProcessingPrecision {
    FLOAT_32,
    FLOAT_64
}

enum class EqOutputRoute(val label: String) {
    SPEAKER("Speaker"),
    WIRED_IEM("Wired / IEM"),
    BLUETOOTH("Bluetooth"),
    USB_DAC("USB DAC")
}

data class EqDspSettings(
    val defaultMode: EqEngineMode = EqEngineMode.GRAPHIC_10,
    val precision: EqProcessingPrecision = EqProcessingPrecision.FLOAT_32,
    val autoBypassBitPerfect: Boolean = true,
    val perDeviceProfile: Boolean = true,
    val autoHeadroomLimiter: Boolean = true,
    val dvcEnabled: Boolean = false,
    val smoothPresetTransition: Boolean = true,
    val parametricBandsCount: Int = 8,
    val showTargetOverlay: Boolean = true
)
