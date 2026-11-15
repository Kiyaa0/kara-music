package com.kana.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DacChipDetectorTest {

    @Test
    fun detectChip_fiioKa13_identifiesDualCs43131AndSgm8262() {
        val info = DacChipDetector.detectChip(
            productName = "FiiO KA13",
            manufacturer = "FiiO",
            vendorId = 0x2fc6,
            productId = 0x0042
        )
        assertNotNull(info)
        assertEquals("Dual Cirrus Logic CS43131 + Dual SGM8262", info?.chipName)
        assertTrue(info?.architecture?.contains("384 kHz") == true)
    }

    @Test
    fun detectChip_moondropDawnPro_identifiesDualCs43131() {
        val info = DacChipDetector.detectChip(
            productName = "Dawn Pro",
            manufacturer = "MOONDROP"
        )
        assertNotNull(info)
        assertEquals("Dual Cirrus Logic CS43131", info?.chipName)
    }

    @Test
    fun detectChip_fiioKa1_identifiesEs9281AcPro() {
        val info = DacChipDetector.detectChip(
            productName = "FiiO KA1",
            manufacturer = "FiiO"
        )
        assertNotNull(info)
        assertEquals("ESS Sabre ES9281AC Pro", info?.chipName)
    }

    @Test
    fun detectChip_fiioKa17_identifiesDualEs9069Q() {
        val info = DacChipDetector.detectChip(
            productName = "FiiO KA17",
            manufacturer = "FiiO"
        )
        assertNotNull(info)
        assertEquals("Dual ESS Sabre ES9069Q + Dual THX AAA 78+", info?.chipName)
    }

    @Test
    fun detectChip_ibassoDc04Pro_identifiesDualCs43131AndRt6863() {
        val info = DacChipDetector.detectChip(
            productName = "iBasso DC04PRO",
            manufacturer = "iBasso Audio"
        )
        assertNotNull(info)
        assertEquals("Dual Cirrus Logic CS43131 + Dual RT6863", info?.chipName)
    }

    @Test
    fun detectChip_cx31993Dongle_identifiesConexantAndMax97220() {
        val info = DacChipDetector.detectChip(
            productName = "JCALLY JM6 Pro CX31993 384KHz",
            manufacturer = "JCALLY"
        )
        assertNotNull(info)
        assertTrue(info?.chipName?.contains("CX31993") == true)
        assertTrue(info?.chipName?.contains("MAX97220") == true)
    }

    @Test
    fun detectChip_alc5686Dongle_identifiesRealtekAlc5686() {
        val info = DacChipDetector.detectChip(
            productName = "ALC5686 Hi-Res Audio",
            manufacturer = "Realtek"
        )
        assertNotNull(info)
        assertEquals("Realtek ALC5686", info?.chipName)
    }

    @Test
    fun detectChip_shanlingUa3_identifiesAkm4493Seq() {
        val info = DacChipDetector.detectChip(
            productName = "Shanling UA3",
            manufacturer = "Shanling"
        )
        assertNotNull(info)
        assertEquals("AKM AK4493SEQ + Dual RT6863", info?.chipName)
    }

    @Test
    fun detectChip_appleAdapter_identifiesAppleCodec() {
        val info = DacChipDetector.detectChip(
            productName = "USB-C to 3.5mm Headphone Jack Adapter",
            manufacturer = "Apple"
        )
        assertNotNull(info)
        assertTrue(info?.chipName?.contains("Apple") == true)
    }

    @Test
    fun detectChip_qudelix5k_identifiesDualEs9218p() {
        val info = DacChipDetector.detectChip(
            productName = "Qudelix-5K",
            manufacturer = "Qudelix, Inc."
        )
        assertNotNull(info)
        assertEquals("Dual ESS Sabre ES9218P + Custom 64-Bit DSP", info?.chipName)
        assertEquals(DacType.BLUETOOTH_DAC, info?.dacType)
    }

    @Test
    fun detectChip_genericUnknownDevice_returnsNullGracefully() {
        val info = DacChipDetector.detectChip(
            productName = "Generic USB Mouse",
            manufacturer = "Logitech"
        )
        assertNull(info)
    }
}
