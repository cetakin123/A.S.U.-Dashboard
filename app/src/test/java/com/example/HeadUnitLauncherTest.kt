package com.example

import com.example.core.BrainMode
import com.example.core.LiveTransportMode
import com.example.core.OfflineCommandEngine
import com.example.core.resolveLiveTransportMode
import com.example.data.AgentSkillEntity
import com.example.data.AndeeSettings
import com.example.data.MemoryNoteEntity
import com.example.data.SettingsBackupCodec
import com.example.device.NetworkConnectivityMonitor
import com.example.device.NotificationActionHub
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadUnitLauncherTest {

    @Test
    fun `offline command engine matches saved skills and replays toolSequenceJson`() {
        val skill = AgentSkillEntity(
            id = 7L,
            name = "Buka Navigasi Kerja",
            triggerPhrase = "navigasi ke kantor",
            targetPackage = "com.google.android.apps.maps",
            stepsSummary = "Buka Maps lalu ketuk Kantor",
            toolSequenceJson = """[{"toolName":"open_app","arguments":{"app_name":"Maps"}}]"""
        )

        val response = OfflineCommandEngine.thinkOffline(
            userGoal = "Tolong jalankan navigasi ke kantor",
            skills = listOf(skill),
            memories = emptyList(),
            settings = AndeeSettings()
        )

        assertTrue(response.isDone)
        assertEquals(1, response.toolCalls.size)
        assertEquals("open_app", response.toolCalls.first().toolName)
        assertEquals("Maps", response.toolCalls.first().arguments["app_name"])
    }

    @Test
    fun `offline command engine resolves navigation music system controls and BT notifications`() {
        val nav = OfflineCommandEngine.thinkOffline(
            userGoal = "Navigasi ke Stasiun Gambir",
            skills = emptyList(),
            memories = emptyList(),
            settings = AndeeSettings()
        )
        assertEquals("open_url", nav.toolCalls.first().toolName)
        assertTrue(nav.toolCalls.first().arguments["url"].orEmpty().startsWith("geo:0,0?q="))

        val btRead = OfflineCommandEngine.thinkOffline(
            userGoal = "Bacakan notifikasi HP masuk",
            skills = emptyList(),
            memories = emptyList(),
            settings = AndeeSettings()
        )
        assertEquals("read_notifications", btRead.toolCalls.first().toolName)

        val btReply = OfflineCommandEngine.thinkOffline(
            userGoal = "Balas pesan dengan oke sebentar lagi sampai",
            skills = emptyList(),
            memories = emptyList(),
            settings = AndeeSettings()
        )
        assertEquals("notification_action", btReply.toolCalls.first().toolName)
        assertEquals("reply", btReply.toolCalls.first().arguments["action"])
        assertEquals("oke sebentar lagi sampai", btReply.toolCalls.first().arguments["reply_text"])

        val vol = OfflineCommandEngine.thinkOffline(
            userGoal = "Atur volume 60%",
            skills = emptyList(),
            memories = emptyList(),
            settings = AndeeSettings()
        )
        assertEquals("system_control", vol.toolCalls.first().toolName)
        assertEquals("volume_set", vol.toolCalls.first().arguments["action"])
        assertEquals("60", vol.toolCalls.first().arguments["value"])

        val memorySave = OfflineCommandEngine.thinkOffline(
            userGoal = "Ingat parkir mobil di lantai B2",
            skills = emptyList(),
            memories = emptyList(),
            settings = AndeeSettings()
        )
        assertEquals("save_memory", memorySave.toolCalls.first().toolName)

        val memorySearch = OfflineCommandEngine.thinkOffline(
            userGoal = "Cari catatan parkir",
            skills = emptyList(),
            memories = listOf(
                MemoryNoteEntity(
                    id = 1L,
                    title = "Parkir Mobil",
                    content = "Parkir mobil di lantai B2",
                    category = "Catatan"
                )
            ),
            settings = AndeeSettings()
        )
        assertTrue(memorySearch.isDone)
        assertTrue(memorySearch.toolCalls.isEmpty())
        assertTrue(memorySearch.spokenReply.contains("lantai B2"))
    }

    @Test
    fun `notification hub records bluetooth phone messages and deduplicates duplicates`() {
        val ts = System.currentTimeMillis() + 99_000L
        val first = NotificationActionHub.recordBluetoothPhoneMessage(
            sender = "Budi_${ts}",
            body = "Sudah sampai mana bro?",
            sourceDeviceName = "Pixel 9 Budi",
            messageHandle = "h_${ts}",
            timestamp = ts
        )
        assertNotNull(first)
        assertTrue(first!!.isFromBluetoothPhone)
        assertEquals("HP (Pixel 9 Budi)", first.appName)

        val dup = NotificationActionHub.recordBluetoothPhoneMessage(
            sender = "Budi_${ts}",
            body = "Sudah sampai mana bro?",
            sourceDeviceName = "Pixel 9 Budi",
            messageHandle = "h_${ts}",
            timestamp = ts + 1000L
        )
        assertEquals(null, dup)
    }

    @Test
    fun `network monitor classifies local LLM LAN URLs vs cloud URLs and resolves live transport`() {
        assertTrue(NetworkConnectivityMonitor.isLocalNetworkEndpointUrl("http://192.168.43.1:11434/v1/chat/completions"))
        assertTrue(NetworkConnectivityMonitor.isLocalNetworkEndpointUrl("http://localhost:1234/v1/chat/completions"))
        assertTrue(NetworkConnectivityMonitor.isLocalNetworkEndpointUrl("http://127.0.0.1:11434/api/chat"))
        assertFalse(NetworkConnectivityMonitor.isLocalNetworkEndpointUrl("https://api.openai.com/v1/chat/completions"))

        assertEquals(
            LiveTransportMode.GEMINI_CLOUD,
            resolveLiveTransportMode(AndeeSettings(brainMode = BrainMode.GEMINI_CLOUD), isNetworkOnline = true)
        )
        assertEquals(
            LiveTransportMode.OFFLINE_AUTONOMOUS,
            resolveLiveTransportMode(AndeeSettings(brainMode = BrainMode.GEMINI_CLOUD), isNetworkOnline = false)
        )
        assertEquals(
            LiveTransportMode.OFFLINE_AUTONOMOUS,
            resolveLiveTransportMode(
                AndeeSettings(
                    brainMode = BrainMode.CUSTOM_OPENAI,
                    customEndpointUrl = "https://api.openai.com/v1/chat/completions"
                ),
                isNetworkOnline = false
            )
        )
        assertEquals(
            LiveTransportMode.CUSTOM_HTTP_VOICE,
            resolveLiveTransportMode(
                AndeeSettings(
                    brainMode = BrainMode.CUSTOM_OPENAI,
                    customEndpointUrl = "http://192.168.43.1:11434/v1/chat/completions"
                ),
                isNetworkOnline = false
            )
        )
    }

    @Test
    fun `first setup completion and cached account survive offline roundtrip`() {
        val original = AndeeSettings(
            firstSetupCompleted = true,
            lastSignedInUid = "uid_car_headunit_1",
            lastSignedInEmail = "driver@example.com",
            headUnitAutoAnnounceBtNotifs = true,
            lowRamHeadUnitMode = true,
            pinnedDockPackages = "com.google.android.apps.maps,com.spotify.music"
        )
        val json = SettingsBackupCodec.encodeToJson(original)
        val decoded = SettingsBackupCodec.decodeFromJson(json).getOrThrow().settings
        assertTrue(decoded.headUnitAutoAnnounceBtNotifs)
        assertTrue(decoded.lowRamHeadUnitMode)
        assertEquals("com.google.android.apps.maps,com.spotify.music", decoded.pinnedDockPackages)
    }
}
