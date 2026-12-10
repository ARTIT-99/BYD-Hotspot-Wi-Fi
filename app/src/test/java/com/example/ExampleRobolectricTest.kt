package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.system.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BYD Hotspot Wifi", appName)
    }

    @Test
    fun `build wifi qr payload formats WPA and open networks`() {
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
}
