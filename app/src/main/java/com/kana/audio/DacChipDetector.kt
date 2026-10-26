package com.kana.audio

/**
 * Model representing detected DAC chipset details and audio architecture.
 */
data class DacChipInfo(
    val chipName: String,
    val architecture: String,
    val brand: String? = null
)

/**
 * Audiophile DAC chip identification engine.
 * Inspects USB device descriptors, vendor/product IDs, and product naming
 * against a curated database of popular USB dongle DACs and chipsets.
 */
object DacChipDetector {

    fun detectChip(
        productName: String,
        manufacturer: String? = null,
        vendorId: Int? = null,
        productId: Int? = null
    ): DacChipInfo? {
        val combined = listOfNotNull(manufacturer, productName).joinToString(" ").trim()
        val upper = combined.uppercase()

        return when {
            // --- Specific Popular Dongle Models ---
            // FiiO
            upper.contains("KA13") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131 + Dual SGM8262",
                architecture = "32-bit / 384 kHz · 550mW Desktop Mode",
                brand = "FiiO / Cirrus Logic"
            )
            upper.contains("KA17") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9069Q + THX AAA 78+",
                architecture = "32-bit / 768 kHz HyperStream® IV",
                brand = "FiiO / ESS Sabre"
            )
            upper.contains("KA5") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic"
            )
            upper.contains("KA3") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "FiiO / ESS Sabre"
            )
            upper.contains("KA11") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131 + SGM8262",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic"
            )
            upper.contains("KA1") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC Pro",
                architecture = "32-bit / 384 kHz HyperStream® II",
                brand = "FiiO / ESS Sabre"
            )
            upper.contains("KA2") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz Balanced DAC",
                brand = "FiiO / Cirrus Logic"
            )
            upper.contains("KA15") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "FiiO / Cirrus Logic"
            )
            upper.contains("BTR5") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "FiiO / ESS Sabre"
            )
            upper.contains("BTR7") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C + THX AAA 28",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "FiiO / ESS Sabre"
            )
            upper.contains("BTR3K") -> DacChipInfo(
                chipName = "Dual AKM AK4377A",
                architecture = "32-bit / 384 kHz High SNR DAC",
                brand = "FiiO / AKM"
            )

            // Moondrop
            upper.contains("DAWN PRO") || (upper.contains("DAWN") && upper.contains("MOONDROP")) -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz Dual MasterHIFI™",
                brand = "Moondrop / Cirrus Logic"
            )
            upper.contains("MOONRIVER") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43198",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Moondrop / Cirrus Logic"
            )
            upper.contains("FREE DSP") || upper.contains("CDSP") || upper.contains("ECHO-B") -> DacChipInfo(
                chipName = "Custom Hi-Res DSP Audio Engine",
                architecture = "32-bit / 384 kHz DSP Architecture",
                brand = "Moondrop"
            )

            // iBasso
            upper.contains("DC04 PRO") || upper.contains("DC04PRO") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131 + Dual RT6863",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "iBasso / Cirrus Logic"
            )
            upper.contains("DC03 PRO") || upper.contains("DC03PRO") || upper.contains("DC03") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "iBasso / Cirrus Logic"
            )
            upper.contains("DC06 PRO") || upper.contains("DC06PRO") || upper.contains("DC06") -> DacChipInfo(
                chipName = "Dual ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "iBasso / ESS Sabre"
            )
            upper.contains("DC07 PRO") -> DacChipInfo(
                chipName = "Quad Cirrus Logic CS43131",
                architecture = "32-bit / 768 kHz Quad DAC Matrix",
                brand = "iBasso / Cirrus Logic"
            )

            // Tanchjim
            upper.contains("SPACE") && (upper.contains("TANCHJIM") || upper.contains("LITE")) -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 768 kHz MasterHIFI™",
                brand = "Tanchjim / Cirrus Logic"
            )

            // Tempotec
            upper.contains("SONATA BHD PRO") || upper.contains("SONATA BHD") -> DacChipInfo(
                chipName = "Dual Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "Tempotec / Cirrus Logic"
            )
            upper.contains("SONATA HD") || upper.contains("SONATA PRO") -> DacChipInfo(
                chipName = "Cirrus Logic CS42L42",
                architecture = "24-bit / 192 kHz Audio Codec",
                brand = "Tempotec / Cirrus Logic"
            )

            // Shanling
            upper.contains("UA3") -> DacChipInfo(
                chipName = "AKM AK4493SEQ + Dual RT6863",
                architecture = "32-bit / 768 kHz VELVET SOUND™",
                brand = "Shanling / AKM"
            )
            upper.contains("UA4") -> DacChipInfo(
                chipName = "ESS Sabre ES9069Q + Dual RT6863",
                architecture = "32-bit / 768 kHz HyperStream® IV",
                brand = "Shanling / ESS Sabre"
            )
            upper.contains("UA2 PLUS") || upper.contains("UA2") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M + RT6863",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "Shanling / ESS Sabre"
            )
            upper.contains("UA1 PLUS") || upper.contains("UA1 PRO") || upper.contains("UA1") -> DacChipInfo(
                chipName = "ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "Shanling / ESS Sabre"
            )

            // Questyle
            upper.contains("M15") && (upper.contains("QUESTYLE") || upper.contains("M15I")) -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC + CMA",
                architecture = "32-bit / 768 kHz Current Mode Amplification",
                brand = "Questyle / ESS Sabre"
            )

            // JCALLY
            upper.contains("JM6 PRO") || (upper.contains("JM6") && upper.contains("JCALLY")) -> DacChipInfo(
                chipName = "Conexant CX31993 + MAX97220 AMP",
                architecture = "32-bit / 384 kHz Hi-Res Codec",
                brand = "JCALLY / Conexant"
            )
            upper.contains("JM20") || upper.contains("JM30") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™",
                brand = "JCALLY / Cirrus Logic"
            )
            upper.contains("JM25") || upper.contains("JA04") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Audio DAC",
                brand = "JCALLY / Realtek"
            )

            // Venture Electronics
            upper.contains("ABIGAIL") -> DacChipInfo(
                chipName = "Conexant CX31993",
                architecture = "32-bit / 384 kHz Hi-Res Audio Codec",
                brand = "Venture Electronics / Conexant"
            )
            upper.contains("AVANI") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Hi-Res DAC",
                brand = "Venture Electronics / Realtek"
            )

            // --- Direct Chip Model Pattern Matches ---
            upper.contains("CS43131") -> DacChipInfo(
                chipName = "Cirrus Logic CS43131",
                architecture = "32-bit / 384 kHz MasterHIFI™ DAC",
                brand = "Cirrus Logic"
            )
            upper.contains("CS43198") -> DacChipInfo(
                chipName = "Cirrus Logic CS43198",
                architecture = "32-bit / 384 kHz MasterHIFI™ DAC",
                brand = "Cirrus Logic"
            )
            upper.contains("CS46L41") -> DacChipInfo(
                chipName = "Cirrus Logic CS46L41",
                architecture = "24-bit / 384 kHz SmartHIFI™",
                brand = "Cirrus Logic"
            )
            upper.contains("CS42L42") -> DacChipInfo(
                chipName = "Cirrus Logic CS42L42",
                architecture = "24-bit / 192 kHz Low Power Audio Codec",
                brand = "Cirrus Logic"
            )

            upper.contains("ES9281AC PRO") || upper.contains("ES9281AC") -> DacChipInfo(
                chipName = "ESS Sabre ES9281AC Pro",
                architecture = "32-bit / 768 kHz HyperStream® II DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9281") -> DacChipInfo(
                chipName = "ESS Sabre ES9281",
                architecture = "32-bit / 768 kHz HyperStream® II DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9280") -> DacChipInfo(
                chipName = "ESS Sabre ES9280C Pro",
                architecture = "32-bit / 384 kHz HyperStream® II DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9038Q2M") || upper.contains("ES9038") -> DacChipInfo(
                chipName = "ESS Sabre ES9038Q2M",
                architecture = "32-bit / 768 kHz Reference DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9039") -> DacChipInfo(
                chipName = "ESS Sabre ES9039Q2M",
                architecture = "32-bit / 768 kHz HyperStream® IV DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9069") || upper.contains("ES9069Q") -> DacChipInfo(
                chipName = "ESS Sabre ES9069Q",
                architecture = "32-bit / 768 kHz HyperStream® IV DAC",
                brand = "ESS Technology"
            )
            upper.contains("ES9219") || upper.contains("ES9219C") -> DacChipInfo(
                chipName = "ESS Sabre ES9219C",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "ESS Technology"
            )
            upper.contains("ES9218") || upper.contains("ES9218P") -> DacChipInfo(
                chipName = "ESS Sabre ES9218P",
                architecture = "32-bit / 384 kHz QUAD DAC+™",
                brand = "ESS Technology"
            )

            upper.contains("CX31993") -> DacChipInfo(
                chipName = "Conexant CX31993" + (if (upper.contains("MAX97220") || upper.contains("PRO")) " + MAX97220 AMP" else ""),
                architecture = "32-bit / 384 kHz Hi-Res Audio Codec",
                brand = "Conexant / Synaptics"
            )
            upper.contains("ALC5686") -> DacChipInfo(
                chipName = "Realtek ALC5686",
                architecture = "32-bit / 384 kHz Audio DAC",
                brand = "Realtek"
            )
            upper.contains("ALC4042") -> DacChipInfo(
                chipName = "Realtek ALC4042",
                architecture = "32-bit / 384 kHz Audio Controller",
                brand = "Realtek"
            )
            upper.contains("ALC4050") -> DacChipInfo(
                chipName = "Realtek ALC4050",
                architecture = "32-bit / 384 kHz Audio Controller",
                brand = "Realtek"
            )

            upper.contains("AK4493") -> DacChipInfo(
                chipName = "AKM AK4493S / AK4493SEQ",
                architecture = "32-bit / 768 kHz VELVET SOUND™ DAC",
                brand = "Asahi Kasei Microdevices"
            )
            upper.contains("AK4377") -> DacChipInfo(
                chipName = "AKM AK4377A",
                architecture = "32-bit / 768 kHz High-Output DAC",
                brand = "Asahi Kasei Microdevices"
            )
            upper.contains("PCM5102") -> DacChipInfo(
                chipName = "Texas Instruments PCM5102A",
                architecture = "32-bit / 384 kHz DirectPath™ DAC",
                brand = "Texas Instruments"
            )
            upper.contains("DSD1793") || (upper.contains("IFI") && (upper.contains("ZEN") || upper.contains("LINK") || upper.contains("HIP"))) -> DacChipInfo(
                chipName = "Burr-Brown DSD1793",
                architecture = "Native Bit-Perfect DSD & DXD DAC",
                brand = "Burr-Brown / Texas Instruments"
            )
            upper.contains("APPLE") && (upper.contains("ADAPTER") || upper.contains("USB-C") || upper.contains("HEADPHONE")) -> DacChipInfo(
                chipName = "Apple Custom Cirrus Audio Codec (A2049)",
                architecture = "24-bit / 48 kHz Ultra-Low Jitter Codec",
                brand = "Apple / Cirrus Logic"
            )

            // Known Vendor IDs fallback
            vendorId == 0x2fc6 -> DacChipInfo(
                chipName = "FiiO High-Resolution Audio DAC",
                architecture = "Audiophile Asynchronous USB DAC",
                brand = "FiiO"
            )
            vendorId == 0x262a -> DacChipInfo(
                chipName = "Shanling High-Resolution Audio DAC",
                architecture = "Audiophile USB DAC Architecture",
                brand = "Shanling"
            )

            else -> null
        }
    }
}
