package com.kana.audio

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors USB Audio device connections (DACs / Dongles / Audio Interfaces).
 * Implements TODO 4.1: detects USB output via AudioDeviceCallback and exposes StateFlow<DacInfo?>.
 */
class UsbDacMonitor(
    private val context: Context,
    private val audioManager: AudioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager,
    private val usbManager: UsbManager? = context.getSystemService(Context.USB_SERVICE) as? UsbManager
) {
    private val _currentDac = MutableStateFlow<DacInfo?>(null)
    val currentDac: StateFlow<DacInfo?> = _currentDac.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isMonitoring = false

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            Log.d(TAG, "Audio devices added: ${addedDevices?.size ?: 0}")
            refreshConnectedDac()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            Log.d(TAG, "Audio devices removed: ${removedDevices?.size ?: 0}")
            refreshConnectedDac()
        }
    }

    fun start() {
        if (isMonitoring) return
        isMonitoring = true
        try {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register AudioDeviceCallback", e)
        }
        refreshConnectedDac()
    }

    fun stop() {
        if (!isMonitoring) return
        isMonitoring = false
        try {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister AudioDeviceCallback", e)
        }
    }

    /**
     * Inspects currently attached audio output devices for USB DACs.
     */
    fun refreshConnectedDac() {
        val outputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val usbDevice = outputDevices.firstOrNull { device ->
            device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }

        if (usbDevice == null) {
            if (_currentDac.value != null) {
                Log.d(TAG, "USB DAC disconnected. Reverting to NoDac.")
                _currentDac.value = null
            }
            return
        }

        val dacInfo = buildDacInfo(usbDevice)
        _currentDac.value = dacInfo
    }

    private fun buildDacInfo(device: AudioDeviceInfo): DacInfo {
        val audioDeviceName = device.productName?.toString().orEmpty().ifBlank { "USB Audio DAC" }

        // Correlate with UsbManager device list to extract hardware VID/PID & manufacturer
        val matchingUsb = findMatchingUsbDevice(audioDeviceName)
        val vendorId = matchingUsb?.vendorId
        val productId = matchingUsb?.productId
        val manufacturer = matchingUsb?.manufacturerName?.takeIf { it.isNotBlank() }
            ?: extractManufacturerFromName(matchingUsb?.productName ?: audioDeviceName)
        val usbProductName = matchingUsb?.productName?.takeIf { it.isNotBlank() }
        val productName = usbProductName ?: audioDeviceName

        // Read supported mixer attributes via API 34+
        val mixerAttributes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            querySupportedMixerAttributes(device)
        } else {
            emptyList()
        }

        val isBitPerfect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            mixerAttributes.any {
                it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
            }
        } else {
            false
        }

        // Detect DAC chipset (e.g. CS43131, ES9281, CX31993, ALC5686, etc.)
        val dacChip = DacChipDetector.detectChip(
            productName = productName,
            manufacturer = manufacturer,
            vendorId = vendorId,
            productId = productId
        )

        return DacInfo(
            deviceId = device.id,
            productName = productName,
            manufacturer = manufacturer,
            vendorId = vendorId,
            productId = productId,
            dacChip = dacChip,
            audioDeviceInfo = device,
            supportedMixerAttributes = mixerAttributes,
            isBitPerfectCapable = isBitPerfect
        )
    }

    private fun findMatchingUsbDevice(productName: String): UsbDevice? {
        val deviceList = usbManager?.deviceList ?: return null
        if (deviceList.isEmpty()) return null

        val normTarget = productName.trim().lowercase()

        // 1. Exact or contains match on productName
        val matchByName = deviceList.values.firstOrNull { usb ->
            val pName = usb.productName?.lowercase() ?: ""
            pName.isNotBlank() && (pName.contains(normTarget) || normTarget.contains(pName))
        }
        if (matchByName != null) return matchByName

        // 2. Fallback to any USB device with Audio Class (Class 1)
        val audioClassDevice = deviceList.values.firstOrNull { usb ->
            for (i in 0 until usb.interfaceCount) {
                if (usb.getInterface(i).interfaceClass == 1) return@firstOrNull true
            }
            false
        }
        if (audioClassDevice != null) return audioClassDevice

        // 3. Fallback to first USB device in list
        return deviceList.values.firstOrNull()
    }

    private fun querySupportedMixerAttributes(device: AudioDeviceInfo): List<AudioMixerAttributes> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return emptyList()
        }
        return try {
            audioManager.getSupportedMixerAttributes(device)
        } catch (e: Exception) {
            Log.e(TAG, "Error querying getSupportedMixerAttributes for ${device.productName}", e)
            emptyList()
        }
    }

    private fun extractManufacturerFromName(name: String): String? {
        val brands = listOf(
            "FiiO", "Moondrop", "iBasso", "Shanling", "Tanchjim", "Tempotec", "JCALLY", "Questyle",
            "Apple", "Venture Electronics", "iFi Audio", "iFi", "Cayin", "Astell&Kern", "Astell & Kern",
            "HiBy", "Hidizs", "AudioQuest", "Qudelix", "Realtek", "Conexant", "Samsung", "Google",
            "Sony", "Colorfly", "Audirect", "Luxury & Precision", "Chord", "E1DA", "Schiit", "Topping",
            "SMSL", "Khadas", "Muse HiFi", "ddHiFi"
        )
        return brands.firstOrNull { name.contains(it, ignoreCase = true) }
    }

    companion object {
        private const val TAG = "KanaUsbDac"
    }
}
