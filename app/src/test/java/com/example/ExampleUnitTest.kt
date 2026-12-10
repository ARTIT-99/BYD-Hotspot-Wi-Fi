package com.example

import com.example.system.HotspotBand
import com.example.system.HotspotController
import com.example.system.QrCodeGenerator
import com.example.system.WifiBandAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun buildWifiQrPayload_formatsWpaAndOpenNetworks() {
        val wpa = QrCodeGenerator.buildWifiQrPayload(
            ssid = "BYD:ATTO3",
            password = "pass;123",
            securityType = "WPA"
        )
        assertEquals("WIFI:T:WPA;S:BYD\\:ATTO3;P:pass\\;123;;", wpa)

        val open = QrCodeGenerator.buildWifiQrPayload(
            ssid = "ATTO3_Open",
            password = "",
            securityType = "NOPASS"
        )
        assertEquals("WIFI:T:nopass;S:ATTO3_Open;;", open)
    }

    @Test
    fun wifiBandAnalyzer_separates24GAnd5GAndComputesSignalPercent() {
        assertEquals(HotspotBand.BAND_2_4_GHZ, WifiBandAnalyzer.classifyBand(2412))
        assertEquals(HotspotBand.BAND_2_4_GHZ, WifiBandAnalyzer.classifyBand(2462))
        assertEquals(HotspotBand.BAND_5_GHZ, WifiBandAnalyzer.classifyBand(5180))
        assertEquals(HotspotBand.BAND_5_GHZ, WifiBandAnalyzer.classifyBand(5745))
        assertNull(WifiBandAnalyzer.classifyBand(0))

        assertEquals(100, WifiBandAnalyzer.rssiToPercent(-45))
        assertEquals(60, WifiBandAnalyzer.rssiToPercent(-70))
        assertEquals(0, WifiBandAnalyzer.rssiToPercent(-105))
    }

    @Test
    fun hotspotController_formatsCountdownAndParsesActiveArpClients() {
        assertEquals("20:00", HotspotController.formatCountdown(1200))
        assertEquals("01:05", HotspotController.formatCountdown(65))
        assertEquals("00:00", HotspotController.formatCountdown(-3))

        val sampleArp = listOf(
            "IP address       HW type     Flags       HW address            Mask     Device",
            "192.168.43.15    0x1         0x2         aa:bb:cc:dd:ee:01     *        ap0",
            "192.168.43.22    0x1         0x0         00:00:00:00:00:00     *        ap0",
            "192.168.43.30    0x1         0x2         aa:bb:cc:dd:ee:02     *        wlan0",
            "10.0.0.2         0x1         0x2         aa:bb:cc:dd:ee:03     *        rmnet_data0"
        )
        val clients = HotspotController.parseConnectedArpClients(
            arpLines = sampleArp,
            hotspotInterfaceNames = setOf("ap0", "wlan0")
        )
        assertEquals(listOf("192.168.43.15", "192.168.43.30"), clients)
    }
}
