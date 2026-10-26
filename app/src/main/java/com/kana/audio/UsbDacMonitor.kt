package com.kana.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
 * Detects USB output via AudioDeviceCallback, UsbManager device list,
 * and system broadcast events (USB attach/detach and headset plug).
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
            mainHandler.postDelayed({ refreshConnectedDac() }, 200)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            Log.d(TAG, "Audio devices removed: ${removedDevices?.size ?: 0}")
            mainHandler.postDelayed({ refreshConnectedDac() }, 200)
        }
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            Log.d(TAG, "Broadcast received: $action")
            if (action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
                action == UsbManager.ACTION_USB_DEVICE_DETACHED ||
                action == AudioManager.ACTION_HEADSET_PLUG
            ) {
                mainHandler.postDelayed({ refreshConnectedDac() }, 300)
            }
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

        try {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
                addAction(AudioManager.ACTION_HEADSET_PLUG)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(usbReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(usbReceiver, filter)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register USB BroadcastReceiver", e)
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

        try {
            context.unregisterReceiver(usbReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister USB BroadcastReceiver", e)
        }
    }

    /**
     * Inspects currently attached audio output devices and connected USB hardware for DACs.
     */
    fun refreshConnectedDac() {
        val outputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        // 1. Direct USB audio device from AudioManager (TYPE_USB_DEVICE / TYPE_USB_HEADSET / TYPE_USB_ACCESSORY)
        var audioDevice = outputDevices.firstOrNull { device ->
            device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            device.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }

        // 2. Check UsbManager device list for any connected USB audio hardware
        val connectedUsb = findAnyConnectedUsbAudioDevice()

        // 3. Fallback: if Android HAL maps USB-C dongle as WIRED_HEADSET or WIRED_HEADPHONES
        if (audioDevice == null && connectedUsb != null) {
            audioDevice = outputDevices.firstOrNull { device ->
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_LINE_ANALOG ||
                device.type == AudioDeviceInfo.TYPE_LINE_DIGITAL
            } ?: outputDevices.firstOrNull { it.isSink }
        }

        if (audioDevice == null && connectedUsb == null) {
            if (_currentDac.value != null) {
                Log.d(TAG, "USB DAC disconnected. Reverting to NoDac.")
                _currentDac.value = null
            }
            return
        }

        val dacInfo = buildDacInfo(audioDevice, connectedUsb)
        _currentDac.value = dacInfo
        Log.i(TAG, "Active DAC detected: ${dacInfo.productName} -> ${dacInfo.dacChip?.chipName}")
    }

    private fun buildDacInfo(device: AudioDeviceInfo?, usbDevice: UsbDevice?): DacInfo {
        val audioDeviceName = device?.productName?.toString().orEmpty().ifBlank { "USB Audio DAC" }
        val matchingUsb = usbDevice ?: findMatchingUsbDevice(audioDeviceName)

        val vendorId = matchingUsb?.vendorId
        val productId = matchingUsb?.productId
        val usbProductName = matchingUsb?.productName?.takeIf { it.isNotBlank() }
        val manufacturer = matchingUsb?.manufacturerName?.takeIf { it.isNotBlank() }
            ?: extractManufacturerFromName(usbProductName ?: audioDeviceName)

        val productName = usbProductName
            ?: if (audioDeviceName.isNotBlank() && audioDeviceName != "USB Audio DAC") audioDeviceName
            else if (vendorId == 0x1b7f) "Kinera Celest CD-2"
            else matchingUsb?.let { "USB DAC (VID 0x%04X)".format(it.vendorId) } ?: audioDeviceName

        // Read supported mixer attributes via API 34+
        val mixerAttributes = if (device != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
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

        // Detect DAC chipset
        val dacChip = DacChipDetector.detectChip(
            productName = productName,
            manufacturer = manufacturer,
            vendorId = vendorId,
            productId = productId
        )

        val fallbackDevice = device ?: audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull()

        return DacInfo(
            deviceId = device?.id ?: (matchingUsb?.deviceId ?: 0),
            productName = productName,
            manufacturer = manufacturer,
            vendorId = vendorId,
            productId = productId,
            dacChip = dacChip,
            audioDeviceInfo = device ?: fallbackDevice,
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

        // 2. Check for audio class / vendor
        return findAnyConnectedUsbAudioDevice()
    }

    private fun findAnyConnectedUsbAudioDevice(): UsbDevice? {
        val deviceList = usbManager?.deviceList ?: return null
        if (deviceList.isEmpty()) return null

        // Priority 1: Check for USB Audio Class interface (interfaceClass == 1)
        val audioClassDevice = deviceList.values.firstOrNull { usb ->
            for (i in 0 until usb.interfaceCount) {
                if (usb.getInterface(i).interfaceClass == 1) return@firstOrNull true
            }
            false
        }
        if (audioClassDevice != null) return audioClassDevice

        // Priority 2: Check for known DAC Vendor IDs
        val knownDacVids = setOf(
            0x1b7f, // Conexant / Synaptics (Celest CD-2, Abigail, JM6, etc.)
            0x0bda, // Realtek (ALC5686, ALC4042, Celest CD-1)
            0x2fc6, // FiiO
            0x05ac, // Apple
            0x3541, // Questyle
            0x262a, // Savitech
            0x1224, // Savitech
            0x2e04, // Comtrue
            0x31b2  // Moondrop / Shanling
        )
        val vidMatch = deviceList.values.firstOrNull { it.vendorId in knownDacVids }
        if (vidMatch != null) return vidMatch

        // Priority 3: Check product/manufacturer name
        val nameMatch = deviceList.values.firstOrNull { usb ->
            val combined = "${usb.manufacturerName.orEmpty()} ${usb.productName.orEmpty()}".uppercase()
            combined.contains("CELEST") || combined.contains("KINERA") || combined.contains("CD-2") ||
            combined.contains("CD2") || combined.contains("AUDIO") || combined.contains("DAC") ||
            combined.contains("HEADPHONE") || combined.contains("FIIO") || combined.contains("MOONDROP") ||
            combined.contains("IBASSO") || combined.contains("SHANLING") || combined.contains("TANCHJIM")
        }
        if (nameMatch != null) return nameMatch

        // Priority 4: Any USB device with at least 1 interface
        return deviceList.values.firstOrNull { it.interfaceCount > 0 }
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
            "SMSL", "Khadas", "Muse HiFi", "ddHiFi", "Kinera", "Celest"
        )
        return brands.firstOrNull { name.contains(it, ignoreCase = true) }
    }

    companion object {
        private const val TAG = "KanaUsbDac"
    }
}
