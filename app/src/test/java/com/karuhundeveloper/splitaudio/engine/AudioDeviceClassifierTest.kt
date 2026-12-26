package com.karuhundeveloper.splitaudio.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDeviceClassifierTest {

    @Test
    fun classifiesCommonOutputAndInputTypes() {
        assertEquals(AudioSinkKind.SPEAKER, AudioDeviceClassifier.classifySink(AudioDeviceClassifier.TYPE_BUILTIN_SPEAKER))
        assertEquals(AudioSinkKind.BLUETOOTH_A2DP, AudioDeviceClassifier.classifySink(AudioDeviceClassifier.TYPE_BLUETOOTH_A2DP))
        assertEquals(AudioSinkKind.WIRED_HEADSET, AudioDeviceClassifier.classifySink(AudioDeviceClassifier.TYPE_WIRED_HEADPHONES))
        assertEquals(AudioSinkKind.USB, AudioDeviceClassifier.classifySink(AudioDeviceClassifier.TYPE_USB_HEADSET))

        assertEquals(AudioSourceKind.PHONE_MIC, AudioDeviceClassifier.classifySource(AudioDeviceClassifier.TYPE_BUILTIN_MIC))
        assertEquals(AudioSourceKind.WIRED_HEADSET_MIC, AudioDeviceClassifier.classifySource(AudioDeviceClassifier.TYPE_WIRED_HEADSET))
        assertEquals(AudioSourceKind.BLUETOOTH_SCO_MIC, AudioDeviceClassifier.classifySource(AudioDeviceClassifier.TYPE_BLUETOOTH_SCO))
        assertEquals(AudioSourceKind.BLUETOOTH_BLE_MIC, AudioDeviceClassifier.classifySource(AudioDeviceClassifier.TYPE_BLE_HEADSET))
    }

    @Test
    fun picksBestOutputAndInputTargets() {
        val speaker = AudioDeviceSnapshot(1, "Speaker", true, AudioDeviceClassifier.TYPE_BUILTIN_SPEAKER, sinkKind = AudioSinkKind.SPEAKER)
        val btA2dp = AudioDeviceSnapshot(2, "JBL Go", true, AudioDeviceClassifier.TYPE_BLUETOOTH_A2DP, sinkKind = AudioSinkKind.BLUETOOTH_A2DP)
        val btSco = AudioDeviceSnapshot(3, "JBL SCO", true, AudioDeviceClassifier.TYPE_BLUETOOTH_SCO, sinkKind = AudioSinkKind.BLUETOOTH_SCO)

        assertEquals(btA2dp, AudioDeviceClassifier.pickBestOutput(listOf(speaker, btSco, btA2dp), OutputTarget.BLUETOOTH))
        assertEquals(speaker, AudioDeviceClassifier.pickBestOutput(listOf(btA2dp, speaker), OutputTarget.SPEAKER))
        assertNull(AudioDeviceClassifier.pickBestOutput(listOf(speaker), OutputTarget.WIRED_USB))

        val phoneMic = AudioDeviceSnapshot(10, "Built-in Mic", false, AudioDeviceClassifier.TYPE_BUILTIN_MIC, sourceKind = AudioSourceKind.PHONE_MIC)
        val usbMic = AudioDeviceSnapshot(11, "USB Mic", false, AudioDeviceClassifier.TYPE_USB_HEADSET, sourceKind = AudioSourceKind.USB_MIC)
        assertEquals(phoneMic, AudioDeviceClassifier.pickBestInput(listOf(usbMic, phoneMic), InputTarget.PHONE_MIC))
        assertEquals(usbMic, AudioDeviceClassifier.pickBestInput(listOf(phoneMic, usbMic), InputTarget.WIRED_HEADSET))
        assertTrue(AudioDeviceClassifier.matchesInputTarget(usbMic, InputTarget.WIRED_HEADSET))
    }
}
