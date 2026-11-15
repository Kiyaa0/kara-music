package com.kana.audio

import android.os.Build

/**
 * Categorization of DAC hardware form-factors.
 */
enum class DacType(val label: String) {
    USB_DONGLE("USB Dongle DAC"),
    DESKTOP_DAC("Desktop DAC & AMP"),
    PORTABLE_AMP_DAC("Portable Battery DAC/AMP"),
    BLUETOOTH_DAC("Bluetooth & USB DAC"),
    DISCRETE_R2R("Discrete R-2R Resistor Ladder DAC"),
    INTERNAL_SOC("Internal SoC Audio Codec")
}

/**
 * Model representing detected DAC chipset details and audio architecture.
 */
data class DacChipInfo(
    val chipName: String,
    val architecture: String,
    val brand: String? = null,
    val maxSamplingRate: String = "384 kHz",
    val maxBitDepth: String = "32-bit",
    val snr: String? = null,
    val thdPlusN: String? = null,
    val outputPower: String? = null,
    val dsdSupport: String? = null,
    val dacType: DacType = DacType.USB_DONGLE
)

/**
 * Audiophile DAC chip identification engine.
 * Inspects USB device descriptors, vendor/product IDs, product naming,
 * and internal SoC hardware properties against a comprehensive database
 * of popular USB dongles, desktop DACs, and mobile audio processors.
 */
object DacChipDetector {

    /**
     * Identifies DAC chip and hardware architecture from USB device attributes.
     */
    fun detectChip(
        productName: String,
        manufacturer: String? = null,
        vendorId: Int? = null,
        productId: Int? = null
    ): DacChipInfo? {
        val combined = listOfNotNull(manufacturer, productName).joinToString(" ").trim()
        val upper = combined.uppercase()

        // 1. Exact USB VID/PID Matches
        val vidPidMatch = detectByVidPid(vendorId, productId, upper)
        if (vidPidMatch != null) return vidPidMatch

        // 2. Specific Brand & Model Name Matches
        return when {
            // ==================== FIIO ====================
            upper.contains("KA17") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9069Q + Dual THX AAA 78+",
                architecture = "32-bit / 768 kHz HyperStream® IV",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "126 dB",
                thdPlusN = "< 0.0004%",
                outputPower = "650mW @ 32Ω (Desktop Mode)",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA15") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198 + Dual SGM8262",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "125 dB",
                thdPlusN = "< 0.0004%",
                outputPower = "560mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA13") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131 + Dual SGM8262",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                thdPlusN = "< 0.0005%",
                outputPower = "550mW @ 32Ω (Desktop Mode)",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA11") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131 + SGM8262",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "125 dB",
                thdPlusN = "< 0.0006%",
                outputPower = "245mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA5") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198 + Dual 8261",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "128 dB",
                thdPlusN = "< 0.00037%",
                outputPower = "265mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA3") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "122 dB",
                thdPlusN = "< 0.0008%",
                outputPower = "240mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA2") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz Balanced DAC",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "125 dB",
                outputPower = "153mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KA1") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC Pro",
                architecture = "32-bit / 384 kHz HyperStream® II",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "114 dB",
                outputPower = "45mW @ 32Ω",
                dsdSupport = "DSD128 DoP",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("BTR7") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C + Dual THX AAA 28",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                outputPower = "320mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.BLUETOOTH_DAC
            )
            upper.contains("BTR15") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                outputPower = "340mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.BLUETOOTH_DAC
            )
            upper.contains("BTR13") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz Balanced DAC",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "124 dB",
                outputPower = "220mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.BLUETOOTH_DAC
            )
            upper.contains("BTR5") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                outputPower = "240mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.BLUETOOTH_DAC
            )
            upper.contains("BTR3K") -> DacChipInfo(
                chipName = "Dual AKM AK4377A",
                architecture = "32-bit / 384 kHz High SNR DAC",
                brand = "FiiO / AKM",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                outputPower = "78mW @ 32Ω Balanced",
                dacType = DacType.BLUETOOTH_DAC
            )
            upper.contains("K11 R2R") || upper.contains("K11_R2R") -> DacChipInfo(
                chipName = "Four-Channel Fully Differential 24-Bit R-2R Resistor Ladder",
                architecture = "NOS/OS Dual Mode 24-bit / 384 kHz",
                brand = "FiiO In-House R-2R",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "24-bit",
                snr = "115 dB",
                outputPower = "1300mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.DISCRETE_R2R
            )
            upper.contains("K11") -> DacChipInfo(
                chipName = "Cirrus Logic CS43198",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "123 dB",
                outputPower = "1400mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.DESKTOP_DAC
            )
            upper.contains("K7") || upper.contains("K7 BT") -> DacChipInfo(
                chipName = "Dual AKM AK4493SEQ + Dual THX AAA 788+",
                architecture = "32-bit / 384 kHz VELVET SOUND™",
                brand = "FiiO / AKM",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                outputPower = "2000mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.DESKTOP_DAC
            )
            upper.contains("K9 PRO") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9038PRO + Dual THX AAA 788+",
                architecture = "32-bit / 768 kHz Flagship Desktop DAC",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "129 dB",
                outputPower = "2100mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.DESKTOP_DAC
            )
            upper.contains("K9") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9068AS + Dual THX AAA 788+",
                architecture = "32-bit / 768 kHz HyperStream® II",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "124 dB",
                outputPower = "2000mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.DESKTOP_DAC
            )
            upper.contains("Q3") || upper.contains("Q3 MQA") -> DacChipInfo(
                chipName = "AKM AK4462 + THX AAA 28",
                architecture = "32-bit / 768 kHz VELVET SOUND™",
                brand = "FiiO / AKM",
                maxSamplingRate = "768 kHz",
                snr = "113 dB",
                outputPower = "300mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.PORTABLE_AMP_DAC
            )
            upper.contains("Q7") -> DacChipInfo(
                chipName = "ESS Sabre ES9038PRO + Dual THX AAA 788+",
                architecture = "32-bit / 768 kHz Reference Transportable",
                brand = "FiiO / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "125 dB",
                outputPower = "3000mW @ 32Ω (Enhanced Over-ear Mode)",
                dsdSupport = "DSD512 Native",
                dacType = DacType.PORTABLE_AMP_DAC
            )

            // ==================== MOONDROP ====================
            upper.contains("DAWN PRO") || (upper.contains("DAWN") && upper.contains("MOONDROP")) -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz Dual MasterHIFI™",
                brand = "Moondrop / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "131 dB",
                thdPlusN = "0.00014% (-117 dB)",
                outputPower = "120mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("MOONRIVER 2 TI") || upper.contains("MOONRIVER2 TI") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198 (Titanium Housing Edition)",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Moondrop / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "131 dB",
                outputPower = "250mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("MOONRIVER") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Moondrop / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "131 dB",
                outputPower = "250mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DISCDREAM") -> DacChipInfo(
                chipName = "Cirrus Logic CS43198 + 6x OPA Linear PSU",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Moondrop / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "115 dB",
                outputPower = "500mW @ 32Ω",
                dacType = DacType.PORTABLE_AMP_DAC
            )
            upper.contains("FREE DSP") || upper.contains("CDSP") || upper.contains("ECHO-B") || upper.contains("MAY DSP") || upper.contains("CHU II DSP") || upper.contains("JIU DSP") -> DacChipInfo(
                chipName = "Custom 32-Bit Audio DSP Engine",
                architecture = "32-bit / 384 kHz Hardware PEQ DSP",
                brand = "Moondrop Custom Audio",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                dacType = DacType.USB_DONGLE
            )

            // ==================== IBASSO ====================
            upper.contains("DC07 PRO") -> DacChipInfo(
                chipName = "Quad Cirrus Logic CS43131 (4-DAC Array)",
                architecture = "32-bit / 768 kHz Quad Matrix DAC",
                brand = "iBasso / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "134 dB",
                thdPlusN = "0.00014% (-117 dB)",
                outputPower = "430mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DC06 PRO") || upper.contains("DC06PRO") || upper.contains("DC06") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "iBasso / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "123 dB",
                outputPower = "320mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DC04 PRO") || upper.contains("DC04PRO") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131 + Dual RT6863",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "iBasso / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "131 dB",
                thdPlusN = "0.00013%",
                outputPower = "280mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DC03 PRO") || upper.contains("DC03PRO") || upper.contains("DC03") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "iBasso / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "127 dB",
                thdPlusN = "< 0.00022%",
                outputPower = "98mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("D16 TAICHI") -> DacChipInfo(
                chipName = "1-Bit Discrete Hardware DAC (16 Sets 8E PWM Array)",
                architecture = "Discrete 1-Bit DSD & PWM Matrix",
                brand = "iBasso In-House Discrete",
                maxSamplingRate = "768 kHz",
                snr = "128 dB",
                outputPower = "1125mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.PORTABLE_AMP_DAC
            )

            // ==================== SHANLING ====================
            upper.contains("UA4") -> DacChipInfo(
                chipName = "ESS Sabre ES9069Q + Dual RT6863",
                architecture = "32-bit / 768 kHz HyperStream® IV",
                brand = "Shanling / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "120 dB",
                outputPower = "227mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("UA3") -> DacChipInfo(
                chipName = "AKM AK4493SEQ + Dual RT6863",
                architecture = "32-bit / 768 kHz VELVET SOUND™",
                brand = "Shanling / AKM",
                maxSamplingRate = "768 kHz",
                snr = "120 dB",
                outputPower = "211mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("UA2 PLUS") || upper.contains("UA2") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M + RT6863",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "Shanling / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "121 dB",
                outputPower = "195mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("UA1 PLUS") || upper.contains("UA1S") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Shanling / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "126 dB",
                outputPower = "80mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("UA1 PRO") || upper.contains("UA1") -> DacChipInfo(
                chipName = "ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "Shanling / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "119 dB",
                outputPower = "80mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("H7") -> DacChipInfo(
                chipName = "AKM AK4191EQ + Dual AK4499EX",
                architecture = "32-bit / 768 kHz VELVET SOUND™ Flagship",
                brand = "Shanling / AKM",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                outputPower = "1300mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.PORTABLE_AMP_DAC
            )
            upper.contains("H5") -> DacChipInfo(
                chipName = "Dual AKM AK4493SEQ + Dual TPA6120A2",
                architecture = "32-bit / 768 kHz VELVET SOUND™",
                brand = "Shanling / AKM",
                maxSamplingRate = "768 kHz",
                snr = "121 dB",
                outputPower = "840mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.PORTABLE_AMP_DAC
            )

            // ==================== TANCHJIM ====================
            upper.contains("SPACE LITE") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Tanchjim / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "126 dB",
                outputPower = "105mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("SPACE") && (upper.contains("TANCHJIM") || upper.contains("DUAL")) -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Tanchjim / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "132 dB",
                thdPlusN = "0.00017%",
                outputPower = "230mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("LUNA") && upper.contains("TANCHJIM") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Tanchjim / Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "132 dB",
                outputPower = "285mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )

            // ==================== TEMPOTEC ====================
            upper.contains("SONATA BHD PRO") || upper.contains("SONATA BHD") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Tempotec / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "131 dB",
                thdPlusN = "0.00012%",
                outputPower = "280mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("SONATA HD V") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219A",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "Tempotec / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "123 dB",
                outputPower = "145mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("SONATA HD") || upper.contains("SONATA PRO") -> DacChipInfo(
                chipName = "Cirrus Logic CS42L42",
                architecture = "24-bit / 192 kHz Audio Codec",
                brand = "Tempotec / Cirrus Logic",
                maxSamplingRate = "192 kHz",
                snr = "115 dB",
                dacType = DacType.USB_DONGLE
            )

            // ==================== QUESTYLE ====================
            upper.contains("M15") && (upper.contains("QUESTYLE") || upper.contains("M15I")) -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC + Dual CMA (Current Mode Amp)",
                architecture = "32-bit / 768 kHz CMA SiP Module",
                brand = "Questyle / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                thdPlusN = "0.0003%",
                outputPower = "22.6mW @ 300Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("M12") && upper.contains("QUESTYLE") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC + CMA",
                architecture = "32-bit / 768 kHz Current Mode Amplification",
                brand = "Questyle / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "126 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )

            // ==================== JCALLY ====================
            upper.contains("JM6 PRO") || (upper.contains("JM6") && upper.contains("JCALLY")) -> DacChipInfo(
                chipName = "Conexant CX31993 + MAX97220 Amplifier",
                architecture = "32-bit / 384 kHz Hi-Res Codec",
                brand = "JCALLY / Conexant",
                maxSamplingRate = "384 kHz",
                snr = "124 dB",
                thdPlusN = "-95 dB",
                outputPower = "60mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("JM20") || upper.contains("JM10") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "JCALLY / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "130 dB",
                outputPower = "95mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("JM25") || upper.contains("JA04") || upper.contains("JM08") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Audio DAC",
                brand = "JCALLY / Realtek",
                maxSamplingRate = "384 kHz",
                snr = "125 dB",
                outputPower = "30mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("JM7") || upper.contains("JM8") -> DacChipInfo(
                chipName = "Conexant CX31993",
                architecture = "32-bit / 384 kHz Hi-Res Audio Codec",
                brand = "JCALLY / Conexant",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                dacType = DacType.USB_DONGLE
            )

            // ==================== KINERA / CELEST ====================
            upper.contains("CD-1") || upper.contains("CD1") || upper.contains("CD 1") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Ultra-Low Power DAC",
                brand = "Kinera Celest / Realtek",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "32-bit",
                snr = "125 dB",
                thdPlusN = "< 0.003% (-95 dB)",
                outputPower = "30mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("CD-2") || upper.contains("CD2") || upper.contains("CD 2") ||
                upper.contains("CELEST") || upper.contains("KINERA") -> DacChipInfo(
                chipName = "Conexant CX31993 + Maxim MAX97220 AMP",
                architecture = "32-bit / 384 kHz Dual Output (3.5mm SE & 4.4mm BAL)",
                brand = "Kinera Celest / Conexant",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "32-bit",
                snr = "124 dB",
                thdPlusN = "< 0.0018% (-95 dB)",
                outputPower = "140mW @ 16Ω / 60mW @ 32Ω",
                dsdSupport = "DSD128 (DoP)",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("RUYI") -> DacChipInfo(
                chipName = "Conexant CX31993 Hi-Fi Audio DSP",
                architecture = "32-bit / 384 kHz Hi-Res Lossless Codec",
                brand = "Kinera Celest",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "32-bit",
                snr = "120 dB",
                dacType = DacType.USB_DONGLE
            )

            // ==================== VENTURE ELECTRONICS ====================
            upper.contains("ABIGAIL PRO") || upper.contains("ABIGAIL") -> DacChipInfo(
                chipName = "Conexant CX31993",
                architecture = "32-bit / 384 kHz Hi-Res Audio Codec",
                brand = "Venture Electronics / Conexant",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                outputPower = "65mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("AVANI") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Audio DAC",
                brand = "Venture Electronics / Realtek",
                maxSamplingRate = "384 kHz",
                snr = "125 dB",
                outputPower = "30mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("MEGATRON") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9018K2M",
                architecture = "32-bit / 384 kHz Desktop DAC & Line Out",
                brand = "Venture Electronics / ESS Sabre",
                maxSamplingRate = "384 kHz",
                outputPower = "500mW @ 32Ω Balanced",
                dacType = DacType.DESKTOP_DAC
            )

            // ==================== IFI AUDIO ====================
            upper.contains("GO LINK") || upper.contains("GOLINK") -> DacChipInfo(
                chipName = "ESS Sabre ES9219C + DRE (Dynamic Range Enhancement)",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "iFi Audio / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                thdPlusN = "0.004%",
                outputPower = "70mW @ 32Ω",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("GO BAR") -> DacChipInfo(
                chipName = "Cirrus Logic CS43198 + GMT Clock",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "iFi Audio / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "132 dB",
                outputPower = "475mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("HIP-DAC") || upper.contains("HIP DAC") || upper.contains("HIPDAC") -> DacChipInfo(
                chipName = "Burr-Brown DSD1793 Multibit DAC",
                architecture = "Bit-Perfect True Native DSD & DXD",
                brand = "iFi Audio / Burr-Brown",
                maxSamplingRate = "384 kHz",
                snr = "117 dB",
                outputPower = "400mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Bit-Perfect",
                dacType = DacType.PORTABLE_AMP_DAC
            )
            upper.contains("ZEN DAC") -> DacChipInfo(
                chipName = "Burr-Brown DSD1793 Multibit DAC",
                architecture = "Bit-Perfect True Native DSD & DXD",
                brand = "iFi Audio / Burr-Brown",
                maxSamplingRate = "384 kHz",
                snr = "113 dB",
                outputPower = "330mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Bit-Perfect",
                dacType = DacType.DESKTOP_DAC
            )

            // ==================== AUDIOQUEST ====================
            upper.contains("DRAGONFLY COBALT") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M + PIC32MX274",
                architecture = "32-bit / 96 kHz Minimum-Phase Slow Roll-Off",
                brand = "AudioQuest / ESS Sabre",
                maxSamplingRate = "96 kHz",
                outputPower = "2.1Vrms Output",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DRAGONFLY RED") -> DacChipInfo(
                chipName = "ESS Sabre ES9016",
                architecture = "32-bit / 96 kHz 64-Bit Bit-Perfect Volume",
                brand = "AudioQuest / ESS Sabre",
                maxSamplingRate = "96 kHz",
                outputPower = "2.1Vrms Output",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("DRAGONFLY BLACK") -> DacChipInfo(
                chipName = "ESS Sabre ES9010",
                architecture = "32-bit / 96 kHz Direct-Coupled DAC",
                brand = "AudioQuest / ESS Sabre",
                maxSamplingRate = "96 kHz",
                outputPower = "1.2Vrms Output",
                dacType = DacType.USB_DONGLE
            )

            // ==================== CAYIN ====================
            upper.contains("RU7") -> DacChipInfo(
                chipName = "Fully Discrete 1-Bit DSD All-to-DSD Resistor Matrix",
                architecture = "1-Bit Pure Discrete DSD DAC",
                brand = "Cayin In-House 1-Bit",
                maxSamplingRate = "384 kHz",
                snr = "114 dB",
                outputPower = "400mW @ 32Ω Balanced",
                dsdSupport = "All-to-DSD256 Hardware",
                dacType = DacType.DISCRETE_R2R
            )
            upper.contains("RU6") -> DacChipInfo(
                chipName = "24-Bit Discrete R-2R Resistor Ladder (96 Resistors)",
                architecture = "24-bit / 384 kHz NOS/OS R-2R Matrix",
                brand = "Cayin In-House R-2R",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "24-bit",
                snr = "113 dB",
                outputPower = "213mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.DISCRETE_R2R
            )

            // ==================== ASTELL&KERN ====================
            upper.contains("HC4") -> DacChipInfo(
                chipName = "AKM AK4493S + Dual DAR (Digital Audio Remaster)",
                architecture = "32-bit / 384 kHz VELVET SOUND™",
                brand = "Astell&Kern / AKM",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                outputPower = "3.0Vrms Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("HC3") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219MQ",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "Astell&Kern / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                outputPower = "2.0Vrms",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("HC2") || upper.contains("HC1") || upper.contains("PEE51") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Astell&Kern / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                outputPower = "4.0Vrms Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )

            // ==================== HIBY ====================
            upper.contains("FC6") -> DacChipInfo(
                chipName = "Darwin R2R Resistor Ladder Architecture (96 Precision Resistors)",
                architecture = "24-bit / 768 kHz Darwin R2R DSP Engine",
                brand = "HiBy In-House Darwin",
                maxSamplingRate = "768 kHz",
                snr = "117 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.DISCRETE_R2R
            )
            upper.contains("FC4") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9218",
                architecture = "32-bit / 768 kHz QUAD DAC+™",
                brand = "HiBy / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "123 dB",
                outputPower = "340mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("FC3") || upper.contains("FC1") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC Pro",
                architecture = "32-bit / 384 kHz HyperStream® II",
                brand = "HiBy / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "114 dB",
                outputPower = "70mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )

            // ==================== HIDIZS ====================
            upper.contains("S9 PRO PLUS") || upper.contains("MARTHA") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M + Physical Filtering Keys",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "Hidizs / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "128 dB",
                outputPower = "180mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("S9 PRO") || upper.contains("S9") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "Hidizs / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "120 dB",
                outputPower = "200mW @ 32Ω Balanced",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("S8 PRO") || upper.contains("ROBIN") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Hidizs / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "128 dB",
                outputPower = "160mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("XO") && upper.contains("HIDIZS") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "Hidizs / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                outputPower = "195mW @ 32Ω Balanced",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )

            // ==================== QUDELIX ====================
            upper.contains("QUDELIX") || (upper.contains("5K") && upper.contains("DAC")) -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9218P + Custom 64-Bit DSP",
                architecture = "32-bit / 384 kHz QUAD DAC+™ with PEQ",
                brand = "Qudelix / ESS Sabre",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                outputPower = "240mW @ 32Ω Balanced",
                dacType = DacType.BLUETOOTH_DAC
            )

            // ==================== OEM ADAPTERS (Apple, Samsung, Google, Meizu) ====================
            upper.contains("APPLE") && (upper.contains("ADAPTER") || upper.contains("USB-C") || upper.contains("HEADPHONE")) -> DacChipInfo(
                chipName = "Apple Custom Cirrus Logic Codec (A2049 / A2155)",
                architecture = "24-bit / 48 kHz Ultra-Low Jitter Codec",
                brand = "Apple / Cirrus Logic",
                maxSamplingRate = "48 kHz",
                maxBitDepth = "24-bit",
                snr = "113 dB",
                outputPower = "1.0Vrms (US) / 0.5Vrms (EU)",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("SAMSUNG") && (upper.contains("TYPE-C") || upper.contains("ADAPTER") || upper.contains("EE-UC10")) -> DacChipInfo(
                chipName = "Cirrus Logic CS46L41 / Realtek ALC5663",
                architecture = "24-bit / 192 kHz SmartHIFI™",
                brand = "Samsung / Cirrus Logic",
                maxSamplingRate = "192 kHz",
                maxBitDepth = "24-bit",
                snr = "110 dB",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("PIXEL") && (upper.contains("ADAPTER") || upper.contains("USB-C")) -> DacChipInfo(
                chipName = "Synaptics CX21988 Hi-Res Codec",
                architecture = "24-bit / 96 kHz Audio DSP Codec",
                brand = "Google / Synaptics",
                maxSamplingRate = "96 kHz",
                maxBitDepth = "24-bit",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("MEIZU") && (upper.contains("HIFI") || upper.contains("PRO")) -> DacChipInfo(
                chipName = "Cirrus Logic CS43131 + TI OPA1622",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Meizu / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                thdPlusN = "0.0003%",
                dsdSupport = "DSD128 Native",
                dacType = DacType.USB_DONGLE
            )

            // ==================== DIRECT CHIP SUBSTRING MATCHES ====================
            upper.contains("CS43131") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™ with Headphone Amp",
                brand = "Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "130 dB",
                thdPlusN = "0.00015% (-115 dB)",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("CS43198") -> DacChipInfo(
                chipName = "Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™ Flagship DAC",
                brand = "Cirrus Logic",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                thdPlusN = "0.00018% (-115 dB)",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("CS46L41") -> DacChipInfo(
                chipName = "Cirrus Logic CS46L41",
                architecture = "24-bit / 384 kHz SmartHIFI™",
                brand = "Cirrus Logic",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "24-bit",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("CS42L42") -> DacChipInfo(
                chipName = "Cirrus Logic CS42L42",
                architecture = "24-bit / 192 kHz Low Power Audio Codec",
                brand = "Cirrus Logic",
                maxSamplingRate = "192 kHz",
                maxBitDepth = "24-bit",
                dacType = DacType.USB_DONGLE
            )

            upper.contains("ES9069") || upper.contains("ES9069Q") -> DacChipInfo(
                chipName = "ESS Sabre ES9069Q",
                architecture = "32-bit / 768 kHz HyperStream® IV 2-Channel DAC",
                brand = "ESS Technology",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                thdPlusN = "-120 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9039") || upper.contains("ES9039Q2M") || upper.contains("ES9039PRO") -> DacChipInfo(
                chipName = "ESS Sabre ES9039Q2M",
                architecture = "32-bit / 768 kHz HyperStream® IV Reference DAC",
                brand = "ESS Technology",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                thdPlusN = "-126 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9038Q2M") || upper.contains("ES9038") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "ESS Technology",
                maxSamplingRate = "768 kHz",
                snr = "129 dB",
                thdPlusN = "-120 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9028") -> DacChipInfo(
                chipName = "ESS Sabre ES9028Q2M",
                architecture = "32-bit / 384 kHz Reference DAC",
                brand = "ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "129 dB",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9281AC PRO") || upper.contains("ES9281AC") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC Pro",
                architecture = "32-bit / 768 kHz HyperStream® II with MQA",
                brand = "ESS Technology",
                maxSamplingRate = "768 kHz",
                snr = "124 dB",
                thdPlusN = "-112 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9280") -> DacChipInfo(
                chipName = "ESS Sabre ES9280C Pro",
                architecture = "32-bit / 384 kHz HyperStream® II DAC",
                brand = "ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9219") || upper.contains("ES9219C") -> DacChipInfo(
                chipName = "ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™ with MQA",
                brand = "ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "121 dB",
                thdPlusN = "-114 dB",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9218") || upper.contains("ES9218P") -> DacChipInfo(
                chipName = "ESS Sabre ES9218P",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "121 dB",
                thdPlusN = "-112 dB",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ES9018") -> DacChipInfo(
                chipName = "ESS Sabre ES9018K2M",
                architecture = "32-bit / 384 kHz HyperStream® Reference DAC",
                brand = "ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "127 dB",
                dacType = DacType.USB_DONGLE
            )

            upper.contains("AK4499") -> DacChipInfo(
                chipName = "AKM AK4499EX Flagship DAC",
                architecture = "32-bit / 1536 kHz VELVET SOUND™ Current Output",
                brand = "Asahi Kasei Microdevices",
                maxSamplingRate = "768 kHz",
                snr = "135 dB",
                thdPlusN = "-124 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.DESKTOP_DAC
            )
            upper.contains("AK4493") -> DacChipInfo(
                chipName = "AKM AK4493S / AK4493SEQ",
                architecture = "32-bit / 768 kHz VELVET SOUND™ Premium DAC",
                brand = "Asahi Kasei Microdevices",
                maxSamplingRate = "768 kHz",
                snr = "123 dB",
                thdPlusN = "-115 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("AK4377") -> DacChipInfo(
                chipName = "AKM AK4377A",
                architecture = "32-bit / 768 kHz High-Output VELVET SOUND™ DAC",
                brand = "Asahi Kasei Microdevices",
                maxSamplingRate = "768 kHz",
                snr = "128 dB",
                thdPlusN = "-109 dB",
                dsdSupport = "DSD256 Native",
                dacType = DacType.USB_DONGLE
            )

            upper.contains("CX31993") || upper.contains("CX 31993") || upper.contains("CX-PRO") || upper.contains("CXPRO") -> DacChipInfo(
                chipName = "Conexant CX31993 + Maxim MAX97220 AMP",
                architecture = "32-bit / 384 kHz Hi-Res Lossless Codec",
                brand = "Conexant / Kinera Celest",
                maxSamplingRate = "384 kHz",
                maxBitDepth = "32-bit",
                snr = "124 dB",
                thdPlusN = "< 0.0018% (-95 dB)",
                outputPower = "140mW @ 16Ω / 60mW @ 32Ω",
                dsdSupport = "DSD128 (DoP)",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("CX21988") -> DacChipInfo(
                chipName = "Synaptics CX21988",
                architecture = "24-bit / 96 kHz Audio DSP Codec",
                brand = "Synaptics",
                maxSamplingRate = "96 kHz",
                maxBitDepth = "24-bit",
                snr = "105 dB",
                dacType = DacType.USB_DONGLE
            )

            upper.contains("ALC5686") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Hi-Res Audio DAC",
                brand = "Realtek",
                maxSamplingRate = "384 kHz",
                snr = "125 dB",
                thdPlusN = "-95 dB",
                outputPower = "30mW @ 32Ω",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ALC4042") || upper.contains("ALC4040") -> DacChipInfo(
                chipName = "Realtek ALC4042",
                architecture = "32-bit / 384 kHz Audio Controller",
                brand = "Realtek",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("ALC4050") -> DacChipInfo(
                chipName = "Realtek ALC4050",
                architecture = "32-bit / 384 kHz Audio Controller",
                brand = "Realtek",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("KT0210") || upper.contains("KT0200") -> DacChipInfo(
                chipName = "KTmicro KT0210",
                architecture = "24-bit / 96 kHz Ultra-Low-Power Audio Codec",
                brand = "KTmicro",
                maxSamplingRate = "96 kHz",
                maxBitDepth = "24-bit",
                snr = "103 dB",
                dacType = DacType.USB_DONGLE
            )
            upper.contains("PCM5102") -> DacChipInfo(
                chipName = "Texas Instruments PCM5102A",
                architecture = "32-bit / 384 kHz DirectPath™ Stereo DAC",
                brand = "Texas Instruments",
                maxSamplingRate = "384 kHz",
                snr = "112 dB",
                dacType = DacType.DESKTOP_DAC
            )

            // Fallback for generic brands
            vendorId == 0x2fc6 -> DacChipInfo(
                chipName = "FiiO High-Resolution Audio DAC",
                architecture = "Audiophile Asynchronous USB Architecture",
                brand = "FiiO",
                maxSamplingRate = "384 kHz",
                dacType = DacType.USB_DONGLE
            )
            vendorId == 0x262a -> DacChipInfo(
                chipName = "Shanling High-Resolution Audio DAC",
                architecture = "Audiophile USB DAC Architecture",
                brand = "Shanling",
                maxSamplingRate = "384 kHz",
                dacType = DacType.USB_DONGLE
            )

            else -> null
        }
    }

    /**
     * Inspects USB Vendor ID & Product ID for known audiophile devices.
     */
    private fun detectByVidPid(vendorId: Int?, productId: Int?, upper: String): DacChipInfo? {
        if (vendorId == null) return null

        return when (vendorId) {
            // FiiO
            0x2fc6 -> when (productId) {
                0xf017 -> DacChipInfo(
                    chipName = "Dual ESS Sabre ES9069Q + Dual THX AAA 78+",
                    architecture = "32-bit / 768 kHz HyperStream® IV",
                    brand = "FiiO / ESS Sabre",
                    maxSamplingRate = "768 kHz",
                    snr = "126 dB",
                    outputPower = "650mW @ 32Ω (Desktop Mode)",
                    dsdSupport = "DSD512 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf015 -> DacChipInfo(
                    chipName = "Dual Cirrus Logic CS43198",
                    architecture = "32-bit / 768 kHz MasterHIFI™",
                    brand = "FiiO / Cirrus Logic",
                    maxSamplingRate = "768 kHz",
                    snr = "125 dB",
                    outputPower = "560mW @ 32Ω Balanced",
                    dsdSupport = "DSD256 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf013 -> DacChipInfo(
                    chipName = "Dual Cirrus Logic CS43131 + Dual SGM8262",
                    architecture = "32-bit / 384 kHz MasterHIFI™",
                    brand = "FiiO / Cirrus Logic",
                    maxSamplingRate = "384 kHz",
                    snr = "122 dB",
                    outputPower = "550mW @ 32Ω",
                    dsdSupport = "DSD256 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf011 -> DacChipInfo(
                    chipName = "Cirrus Logic CS43131 + SGM8262",
                    architecture = "32-bit / 384 kHz MasterHIFI™",
                    brand = "FiiO / Cirrus Logic",
                    maxSamplingRate = "384 kHz",
                    snr = "125 dB",
                    outputPower = "245mW @ 32Ω",
                    dsdSupport = "DSD256 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf005 -> DacChipInfo(
                    chipName = "Dual Cirrus Logic CS43198",
                    architecture = "32-bit / 768 kHz MasterHIFI™",
                    brand = "FiiO / Cirrus Logic",
                    maxSamplingRate = "768 kHz",
                    snr = "128 dB",
                    outputPower = "265mW @ 32Ω Balanced",
                    dsdSupport = "DSD256 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf003 -> DacChipInfo(
                    chipName = "ESS Sabre ES9038Q2M",
                    architecture = "32-bit / 768 kHz Reference DAC",
                    brand = "FiiO / ESS Sabre",
                    maxSamplingRate = "768 kHz",
                    snr = "122 dB",
                    outputPower = "240mW @ 32Ω Balanced",
                    dsdSupport = "DSD512 Native",
                    dacType = DacType.USB_DONGLE
                )
                0xf021 -> DacChipInfo(
                    chipName = "Four-Channel Fully Differential 24-Bit R-2R Matrix",
                    architecture = "NOS/OS Dual Mode 24-bit / 384 kHz",
                    brand = "FiiO In-House R-2R",
                    maxSamplingRate = "384 kHz",
                    maxBitDepth = "24-bit",
                    outputPower = "1300mW @ 32Ω Balanced",
                    dacType = DacType.DISCRETE_R2R
                )
                else -> null
            }
            // Apple
            0x05ac -> when (productId) {
                0x110a, 0x110b -> DacChipInfo(
                    chipName = "Apple Custom Cirrus Audio Codec (A2049 / A2155)",
                    architecture = "24-bit / 48 kHz Low-Jitter Codec",
                    brand = "Apple / Cirrus Logic",
                    maxSamplingRate = "48 kHz",
                    maxBitDepth = "24-bit",
                    snr = "113 dB",
                    dacType = DacType.USB_DONGLE
                )
                else -> null
            }
            // Conexant / Synaptics (e.g. CX31993 dongles)
            0x1b7f -> when {
                upper.contains("ABIGAIL") -> DacChipInfo(
                    chipName = "Conexant CX31993",
                    architecture = "32-bit / 384 kHz Hi-Res Audio Codec",
                    brand = "Venture Electronics / Conexant",
                    maxSamplingRate = "384 kHz",
                    snr = "120 dB",
                    outputPower = "65mW @ 32Ω",
                    dacType = DacType.USB_DONGLE
                )
                upper.contains("JM6") -> DacChipInfo(
                    chipName = "Conexant CX31993 + MAX97220 Amplifier",
                    architecture = "32-bit / 384 kHz Hi-Res Codec",
                    brand = "JCALLY / Conexant",
                    maxSamplingRate = "384 kHz",
                    snr = "124 dB",
                    outputPower = "60mW @ 32Ω",
                    dacType = DacType.USB_DONGLE
                )
                else -> DacChipInfo(
                    chipName = "Conexant CX31993 + Maxim MAX97220 AMP",
                    architecture = "32-bit / 384 kHz Dual Output (3.5mm SE & 4.4mm BAL)",
                    brand = "Kinera Celest / Conexant",
                    maxSamplingRate = "384 kHz",
                    maxBitDepth = "32-bit",
                    snr = "124 dB",
                    thdPlusN = "< 0.0018% (-95 dB)",
                    outputPower = "140mW @ 16Ω / 60mW @ 32Ω",
                    dsdSupport = "DSD128 (DoP)",
                    dacType = DacType.USB_DONGLE
                )
            }
            // Realtek (ALC5686 / ALC4042)
            0x0bda -> when (productId) {
                0x4c56 -> DacChipInfo(
                    chipName = "Realtek ALC5686",
                    architecture = "32-bit / 384 kHz Audio DAC",
                    brand = "Realtek",
                    maxSamplingRate = "384 kHz",
                    snr = "125 dB",
                    dacType = DacType.USB_DONGLE
                )
                0x4050 -> DacChipInfo(
                    chipName = "Realtek ALC4050",
                    architecture = "32-bit / 384 kHz Audio Controller",
                    brand = "Realtek",
                    maxSamplingRate = "384 kHz",
                    dacType = DacType.USB_DONGLE
                )
                else -> null
            }
            // Questyle
            0x3541 -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC + Dual CMA Module",
                architecture = "32-bit / 768 kHz Current Mode Amplification",
                brand = "Questyle / ESS Sabre",
                maxSamplingRate = "768 kHz",
                snr = "130 dB",
                dsdSupport = "DSD512 Native",
                dacType = DacType.USB_DONGLE
            )
            else -> null
        }
    }

    /**
     * Reads internal smartphone SoC hardware audio processor details
     * when no external USB DAC is connected (Internal Speaker / 3.5mm Jack).
     */
    fun detectInternalDac(): DacChipInfo {
        val hardware = Build.HARDWARE.lowercase()
        val board = Build.BOARD.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val model = Build.MODEL.lowercase()

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                Build.SOC_MODEL.lowercase()
            } catch (_: Throwable) {
                ""
            }
        } else {
            ""
        }

        val allProps = "$hardware $board $socModel $manufacturer $model"

        return when {
            // LG Quad DAC flagships (V20, V30, V40, V50, V60, G6, G7, G8)
            allProps.contains("lm-v") || allProps.contains("lm-g") || (manufacturer.contains("lge") && (model.contains("v50") || model.contains("v60") || model.contains("v40") || model.contains("v30") || model.contains("g8"))) -> DacChipInfo(
                chipName = "ESS Sabre ES9218P / ES9018 Quad DAC™",
                architecture = "32-bit / 384 kHz Audiophile Quad DAC Hardware",
                brand = "LG / ESS Technology",
                maxSamplingRate = "384 kHz",
                snr = "130 dB",
                thdPlusN = "0.0002%",
                outputPower = "2.0Vrms High Impedance Mode",
                dsdSupport = "DSD256 Native",
                dacType = DacType.INTERNAL_SOC
            )

            // Asus ROG Phone (Dual Smart AMPs + Qualcomm Audio)
            allProps.contains("asus") && (allProps.contains("rog") || allProps.contains("zenfone")) -> DacChipInfo(
                chipName = "Cirrus Logic CS35L45 Dual Smart AMPs + Qualcomm Hi-Res",
                architecture = "32-bit / 384 kHz Dirac HD Sound™",
                brand = "Asus / Cirrus Logic",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Qualcomm Snapdragon 8 Gen 1 / Gen 2 / Gen 3 / Gen 4
            allProps.contains("sm8650") || allProps.contains("sm8550") || allProps.contains("sm8450") || allProps.contains("sm8475") || allProps.contains("taro") || allProps.contains("kalama") || allProps.contains("pineapple") || allProps.contains("sun") || allProps.contains("qcom") && (allProps.contains("8 gen") || allProps.contains("gen 2") || allProps.contains("gen 3") || allProps.contains("gen 1")) -> DacChipInfo(
                chipName = "Qualcomm Aqstic™ WCD9385 / WCD9380 Hi-Fi Audio Codec",
                architecture = "32-bit / 384 kHz Ultra-Low Distortion DSD/PCM Engine",
                brand = "Qualcomm Aqstic™",
                maxSamplingRate = "384 kHz",
                snr = "122 dB",
                thdPlusN = "-108 dB (0.0004%)",
                outputPower = "Native Direct Driver",
                dsdSupport = "DSD256 Native",
                dacType = DacType.INTERNAL_SOC
            )

            // Qualcomm Snapdragon 865 / 870 / 888 / 888+
            allProps.contains("sm8350") || allProps.contains("sm8250") || allProps.contains("lahaina") || allProps.contains("kona") -> DacChipInfo(
                chipName = "Qualcomm Aqstic™ WCD9385 / WCD9341 Audio Subsystem",
                architecture = "32-bit / 384 kHz Golden Ears Architecture",
                brand = "Qualcomm Aqstic™",
                maxSamplingRate = "384 kHz",
                snr = "120 dB",
                thdPlusN = "-105 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Qualcomm Snapdragon 7 series / Midrange (SM7475, SM7325, etc.)
            allProps.contains("sm7") || allProps.contains("yupik") || allProps.contains("crow") -> DacChipInfo(
                chipName = "Qualcomm Aqstic™ Integrated Audio Subsystem",
                architecture = "24-bit / 192 kHz Hi-Res Audio Subsystem",
                brand = "Qualcomm Aqstic™",
                maxSamplingRate = "192 kHz",
                maxBitDepth = "24-bit",
                snr = "115 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Qualcomm Snapdragon General
            allProps.contains("qcom") || allProps.contains("qualcomm") || allProps.contains("snapdragon") || allProps.contains("bengal") || allProps.contains("trinket") -> DacChipInfo(
                chipName = "Qualcomm Integrated Audio Codec (WCD9370/PMIC)",
                architecture = "24-bit / 192 kHz Qualcomm Audio Architecture",
                brand = "Qualcomm",
                maxSamplingRate = "192 kHz",
                maxBitDepth = "24-bit",
                snr = "110 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // MediaTek Dimensity 9000 / 9200 / 9300 / 8000 series
            allProps.contains("mt6989") || allProps.contains("mt6985") || allProps.contains("mt6983") || allProps.contains("mt6895") || allProps.contains("dimensity 9") || allProps.contains("dimensity 8") -> DacChipInfo(
                chipName = "MediaTek Hi-Res Audio Engine with Ultra-Low Latency DSP",
                architecture = "32-bit / 192 kHz Dynamic Range Audio Processor",
                brand = "MediaTek",
                maxSamplingRate = "192 kHz",
                snr = "115 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // MediaTek General (Helio / Dimensity)
            allProps.contains("mtk") || allProps.contains("mediatek") || allProps.contains("mt6") -> DacChipInfo(
                chipName = "MediaTek Integrated Audio Codec Subsystem",
                architecture = "24-bit / 96 kHz Audio DSP",
                brand = "MediaTek",
                maxSamplingRate = "96 kHz",
                maxBitDepth = "24-bit",
                dacType = DacType.INTERNAL_SOC
            )

            // Samsung Exynos (Galaxy flagship & midrange)
            allProps.contains("exynos") || allProps.contains("s5e") || (manufacturer.contains("samsung") && (allProps.contains("universal") || allProps.contains("erd"))) -> DacChipInfo(
                chipName = "Samsung Exynos Ultra High-Quality (UHQ) Audio Codec",
                architecture = "32-bit / 384 kHz UHQ Audio Engine",
                brand = "Samsung Electronics",
                maxSamplingRate = "384 kHz",
                snr = "118 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Google Tensor (Pixel 6, 7, 8, 9 series)
            allProps.contains("tensor") || allProps.contains("gs101") || allProps.contains("gs201") || allProps.contains("zuma") -> DacChipInfo(
                chipName = "Google Tensor HD Audio Subsystem (Cirrus Smart AMPs)",
                architecture = "32-bit / 384 kHz Spatial Audio Processor",
                brand = "Google Tensor",
                maxSamplingRate = "384 kHz",
                snr = "115 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Vivo Hi-Fi Phones
            allProps.contains("vivo") -> DacChipInfo(
                chipName = "Vivo Custom Hi-Fi Audio Codec Subsystem",
                architecture = "24-bit / 192 kHz Direct Hi-Fi Audio Engine",
                brand = "Vivo Hi-Fi",
                maxSamplingRate = "192 kHz",
                maxBitDepth = "24-bit",
                snr = "115 dB",
                dacType = DacType.INTERNAL_SOC
            )

            // Default fallback
            else -> DacChipInfo(
                chipName = "Internal SoC Audio Codec (AudioFlinger)",
                architecture = "Standard Android Audio Subsystem",
                brand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
                maxSamplingRate = "48 kHz",
                maxBitDepth = "16-bit",
                dacType = DacType.INTERNAL_SOC
            )
        }
    }
}
