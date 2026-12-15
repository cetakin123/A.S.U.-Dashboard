package com.example.core

import com.example.data.AgentSkillEntity
import com.example.data.AndeeSettings
import com.example.data.MemoryNoteEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.net.URLEncoder

/**
 * Deterministic zero-internet autonomous engine for A.S.U Car Head Unit.
 * Executes saved Skills (via direct toolSequenceJson replay), device/system controls,
 * app/navigation launching, Notebook memory read/write, and Bluetooth/system notification actions
 * without needing Gemini Cloud or internet connectivity.
 */
object OfflineCommandEngine {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val listOfMapsAdapter by lazy {
        val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        val listType = Types.newParameterizedType(List::class.java, mapType)
        moshi.adapter<List<Map<String, Any?>>>(listType)
    }

    fun parseToolSequence(json: String): List<AgentToolCall> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        return runCatching {
            val rawList = listOfMapsAdapter.fromJson(trimmed).orEmpty()
            rawList.mapNotNull { item ->
                val toolName = (item["toolName"] as? String
                    ?: item["name"] as? String
                    ?: item["tool"] as? String).orEmpty().trim()
                if (toolName.isEmpty()) return@mapNotNull null

                val args = linkedMapOf<String, String>()
                val rawArgs = item["arguments"] as? Map<*, *> ?: item["args"] as? Map<*, *>
                rawArgs?.forEach { (k, v) ->
                    val key = k?.toString()?.trim().orEmpty()
                    if (key.isNotEmpty() && v != null) {
                        args[key] = v.toString()
                    }
                }
                item.forEach { (k, v) ->
                    if (k !in setOf("toolName", "name", "tool", "arguments", "args") && v != null && !args.containsKey(k)) {
                        args[k] = v.toString()
                    }
                }
                AgentToolCall(toolName = toolName, arguments = args)
            }
        }.getOrDefault(emptyList())
    }

    fun thinkOffline(
        userGoal: String,
        skills: List<AgentSkillEntity>,
        memories: List<MemoryNoteEntity>,
        settings: AndeeSettings,
        currentPackage: String = "",
        stepHistory: List<String> = emptyList()
    ): BrainDecision {
        val cleanGoal = userGoal.trim()
        val lower = normalizeText(cleanGoal)
        val userName = settings.userCallName.ifBlank { "Bos" }
        val agentName = settings.agentCallName.ifBlank { "A.S.U" }

        // If a previous offline step already executed a tool, finish cleanly without looping
        if (stepHistory.isNotEmpty()) {
            val lastOutcome = stepHistory.lastOrNull().orEmpty()
                .replace(Regex("\\[STATUS LAYAR:[^]]*]"), "")
                .trim()
            val summaryReply = if (lastOutcome.isNotBlank()) {
                AgentBrain.humanizeToolOutcomeFallback(lastOutcome.substringAfter(": "), settings)
            } else {
                "Siap $userName, sudah kujalankan secara offline."
            }
            return BrainDecision(
                mood = OrbMood.SUCCESS,
                thought = "Eksekusi offline selesai setelah menjalankan tool.",
                spokenReply = summaryReply,
                toolCalls = emptyList(),
                isDone = true
            )
        }

        // 1. Direct Skill match or explicit "Jalankan skill '...'" from UI/Voice
        val matchedSkill = findBestMatchingSkill(cleanGoal, lower, currentPackage, skills)
        if (matchedSkill != null) {
            val replayedCalls = parseToolSequence(matchedSkill.toolSequenceJson)
            if (replayedCalls.isNotEmpty()) {
                val launchPrepend = if (matchedSkill.targetPackage.isNotBlank() &&
                    !currentPackage.equals(matchedSkill.targetPackage, ignoreCase = true) &&
                    replayedCalls.firstOrNull()?.toolName != "open_app"
                ) {
                    listOf(
                        AgentToolCall(
                            toolName = "open_app",
                            arguments = mapOf(
                                "app_name" to matchedSkill.targetPackage,
                                "expect_app" to matchedSkill.targetPackage
                            )
                        )
                    )
                } else {
                    emptyList()
                }
                val combinedCalls = (launchPrepend + replayedCalls).take(10)
                return BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline Skill Replay: ${matchedSkill.name} (${combinedCalls.size} aksi)",
                    spokenReply = "Oke $userName, menjalankan skill ${matchedSkill.name} secara offline.",
                    toolCalls = combinedCalls,
                    isDone = true
                )
            } else if (matchedSkill.targetPackage.isNotBlank()) {
                return BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Membuka aplikasi target Skill offline: ${matchedSkill.name}",
                    spokenReply = "Membuka aplikasi untuk skill ${matchedSkill.name} ya, $userName.",
                    toolCalls = listOf(
                        AgentToolCall("open_app", mapOf("app_name" to matchedSkill.targetPackage))
                    ),
                    isDone = true
                )
            }
        }

        // 2. Notification reading & quick reply/archive (including Bluetooth phone notifications)
        if (containsAnyPhrase(lower, "balas pesan", "balas notif", "balas chat", "reply notif", "reply message", "balas ke")) {
            val replyPayload = extractAfterKeywords(
                cleanGoal,
                listOf(
                    "balas pesan dengan",
                    "balas notif dengan",
                    "balas chat dengan",
                    "dengan pesan",
                    "dengan kalimat",
                    "dengan isi",
                    "isinya",
                    "bilang",
                    "katakan",
                    "bahwa",
                    "reply",
                    "balas pesan",
                    "balas notif",
                    "balas chat",
                    "balas ke",
                    "balas"
                )
            ).trim().removePrefix("dengan ").trim().trim(':', '"', ' ')
            return if (replyPayload.isNotBlank()) {
                BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline: membalas notifikasi HP/BT",
                    spokenReply = "Siap $userName, membalas pesan dengan \"$replyPayload\".",
                    toolCalls = listOf(
                        AgentToolCall(
                            toolName = "notification_action",
                            arguments = mapOf("action" to "reply", "reply_text" to replyPayload)
                        )
                    ),
                    isDone = true
                )
            } else {
                BrainDecision(
                    mood = OrbMood.CONFUSED,
                    thought = "Offline: isi balasan belum disebutkan",
                    spokenReply = "Mau dibalas dengan kalimat apa, $userName? Katakan misalnya: balas pesan saya lagi di jalan.",
                    toolCalls = emptyList(),
                    isDone = true
                )
            }
        }

        if (containsAnyPhrase(lower, "arsip notif", "arsipkan", "hapus notif", "tutup notif", "dismiss notif", "tandai terbaca")) {
            val action = when {
                lower.contains("arsip") -> "archive"
                lower.contains("hapus") || lower.contains("tutup") || lower.contains("dismiss") -> "dismiss"
                else -> "mark_read"
            }
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline: aksi notifikasi $action",
                spokenReply = "Oke $userName, memproses notifikasi terbaru.",
                toolCalls = listOf(AgentToolCall("notification_action", mapOf("action" to action))),
                isDone = true
            )
        }

        if (containsAnyPhrase(lower, "baca notif", "bacakan notif", "ada notif", "notifikasi masuk", "pesan masuk", "ada pesan", "cek notif", "read notif", "notifikasi bluetooth")) {
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline: membaca daftar notifikasi",
                spokenReply = "Sebentar $userName, kubacakan notifikasi terbarumu.",
                toolCalls = listOf(AgentToolCall("read_notifications", emptyMap())),
                isDone = true
            )
        }

        // 3. System Control (volume, mute, wifi, bluetooth, hotspot, flashlight, settings, battery, display)
        parseOfflineSystemControl(lower)?.let { (action, value, replyLabel) ->
            val args = buildMap {
                put("action", action)
                if (!value.isNullOrBlank()) put("value", value)
            }
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline system_control($action)",
                spokenReply = "Oke $userName, $replyLabel.",
                toolCalls = listOf(AgentToolCall("system_control", args)),
                isDone = true
            )
        }

        // 4. Global Navigation Actions
        parseOfflineGlobalAction(lower)?.let { (action, replyLabel) ->
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline global_action($action)",
                spokenReply = replyLabel,
                toolCalls = listOf(AgentToolCall("global_action", mapOf("action" to action))),
                isDone = true
            )
        }

        // 5. Navigation / Maps ("navigasi ke ...", "arahkan ke ...", "rute ke ...")
        if (containsAnyPhrase(lower, "navigasi ke", "arahkan ke", "rute ke", "petunjuk jalan ke", "buka maps ke", "maps ke", "antar ke")) {
            val dest = extractAfterKeywords(
                cleanGoal,
                listOf("navigasi ke", "arahkan ke", "rute ke", "petunjuk jalan ke", "buka maps ke", "maps ke", "antar ke")
            ).trim()
            return if (dest.isNotBlank()) {
                val encoded = runCatching { URLEncoder.encode(dest, "UTF-8") }.getOrDefault(dest.replace(' ', '+'))
                BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline navigasi GPS ke '$dest'",
                    spokenReply = "Membuka navigasi peta menuju $dest ya, $userName.",
                    toolCalls = listOf(AgentToolCall("open_url", mapOf("url" to "geo:0,0?q=$encoded"))),
                    isDone = true
                )
            } else {
                BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline membuka Maps",
                    spokenReply = "Membuka aplikasi peta sekarang, $userName.",
                    toolCalls = listOf(AgentToolCall("open_app", mapOf("app_name" to "Maps"))),
                    isDone = true
                )
            }
        }

        // 6. Music / Media ("putar lagu ...", "nyalakan musik ...", "play ...")
        if (lower.startsWith("putar ") || lower.startsWith("nyalakan musik") || lower.startsWith("setel lagu") || lower.startsWith("play ")) {
            val songQuery = extractAfterKeywords(
                cleanGoal,
                listOf("putar lagu", "putar musik", "putar video", "putar", "nyalakan musik", "setel lagu", "play")
            ).trim()
            return when {
                lower.contains("spotify") -> BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline membuka Spotify",
                    spokenReply = "Membuka Spotify ya, $userName.",
                    toolCalls = listOf(AgentToolCall("open_app", mapOf("app_name" to "Spotify"))),
                    isDone = true
                )
                songQuery.isNotBlank() -> BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline memutar media '$songQuery'",
                    spokenReply = "Mencoba memutar $songQuery di pemutar musik/YouTube.",
                    toolCalls = listOf(AgentToolCall("play_youtube", mapOf("query" to songQuery, "auto_play" to "true"))),
                    isDone = true
                )
                else -> BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline membuka aplikasi Musik",
                    spokenReply = "Membuka pemutar musik sekarang, $userName.",
                    toolCalls = listOf(AgentToolCall("open_app", mapOf("app_name" to "Musik"))),
                    isDone = true
                )
            }
        }

        // 7. Phone Call / Dialer
        if (containsAnyPhrase(lower, "telepon ", "hubungi ", "panggil ", "buka telepon", "buka dialer")) {
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline membuka aplikasi Telepon",
                spokenReply = "Membuka aplikasi telepon ya, $userName.",
                toolCalls = listOf(AgentToolCall("open_app", mapOf("app_name" to "Telepon"))),
                isDone = true
            )
        }

        // 8. Launch App ("buka ...", "jalankan ...", "open ...")
        if (lower.startsWith("buka ") || lower.startsWith("open ") || lower.startsWith("jalankan ")) {
            val targetApp = extractAfterKeywords(cleanGoal, listOf("buka aplikasi", "open app", "buka", "open", "jalankan")).trim()
            if (targetApp.isNotBlank()) {
                return BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline membuka aplikasi '$targetApp'",
                    spokenReply = "Oke $userName, membuka $targetApp.",
                    toolCalls = listOf(AgentToolCall("open_app", mapOf("app_name" to targetApp))),
                    isDone = true
                )
            }
        }

        // 9. Time & Location
        if (containsAnyPhrase(lower, "jam berapa", "pukul berapa", "tanggal berapa", "hari apa", "waktu sekarang", "lokasi saya", "lokasi sekarang", "di mana saya", "dimana saya")) {
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline membaca waktu & lokasi lokal",
                spokenReply = "Sebentar $userName, kucek waktu dan lokasi perangkat.",
                toolCalls = listOf(AgentToolCall("get_time_and_location", emptyMap())),
                isDone = true
            )
        }

        // 10. Memory Save & Search (Notebook Room DB offline)
        if (lower.startsWith("ingat ") || lower.startsWith("catat ") || lower.startsWith("simpan catatan ")) {
            val noteContent = extractAfterKeywords(
                cleanGoal,
                listOf("ingat bahwa", "ingat kalau", "ingatkan saya", "ingat", "catat bahwa", "catat", "simpan catatan")
            ).trim()
            if (noteContent.isNotBlank() && !AgentBrain.containsPotentialSecretLeak(noteContent)) {
                val title = noteContent.split(Regex("\\s+")).take(4).joinToString(" ").ifBlank { "Catatan Offline" }
                return BrainDecision(
                    mood = OrbMood.EXECUTING,
                    thought = "Offline menyimpan catatan lokal ke Notebook",
                    spokenReply = "Oke $userName, sudah kucatat di Notebook lokal.",
                    toolCalls = listOf(
                        AgentToolCall(
                            toolName = "save_memory",
                            arguments = mapOf("title" to title, "content" to noteContent, "category" to "Catatan")
                        )
                    ),
                    isDone = true
                )
            }
        }

        if (containsAnyPhrase(lower, "cari catatan", "cek catatan", "cek memori", "apa yang kamu ingat", "ingatan tentang")) {
            val query = extractAfterKeywords(
                cleanGoal,
                listOf("cari catatan tentang", "cari catatan", "cek catatan", "cek memori", "apa yang kamu ingat tentang", "ingatan tentang")
            ).trim()
            val directHit = memories.firstOrNull { note ->
                query.isNotBlank() && (note.title.contains(query, ignoreCase = true) || note.content.contains(query, ignoreCase = true))
            }
            if (directHit != null) {
                return BrainDecision(
                    mood = OrbMood.HAPPY,
                    thought = "Offline membaca memori Notebook yang cocok",
                    spokenReply = "Dari catatan lokalmu '${directHit.title}': ${directHit.content}",
                    toolCalls = emptyList(),
                    isDone = true
                )
            }
            return BrainDecision(
                mood = OrbMood.EXECUTING,
                thought = "Offline mencari Notebook lokal",
                spokenReply = "Sebentar $userName, kucari di Notebook lokal.",
                toolCalls = listOf(AgentToolCall("search_memory", mapOf("query" to query.ifBlank { cleanGoal }))),
                isDone = true
            )
        }

        // 11. Conversational Greetings & Offline Help
        if (containsAnyPhrase(lower, "halo", "hai", "hello", "selamat pagi", "selamat siang", "selamat sore", "selamat malam", "apa kabar")) {
            return BrainDecision(
                mood = OrbMood.HAPPY,
                thought = "Sapaan dalam mode offline otonom",
                spokenReply = "Halo $userName! $agentName aktif di Mode Offline Otonom. Kamu bisa suruh buka aplikasi, atur volume/Bluetooth, navigasi peta, bacakan notifikasi HP, atau jalankan Skill tersimpan.",
                toolCalls = emptyList(),
                isDone = true
            )
        }

        return BrainDecision(
            mood = OrbMood.CONFUSED,
            thought = "Tidak ada internet/LLM lokal aktif dan perintah tidak cocok dengan perintah offline bawaan.",
            spokenReply = "Saat ini head unit sedang offline dan belum terhubung ke LLM lokal. Aku tetap bisa membantu buka aplikasi, navigasi Maps, atur volume atau Bluetooth, bacakan notifikasi HP, catat ke Notebook, atau jalankan Skill tersimpan ya, $userName.",
            toolCalls = emptyList(),
            isDone = true
        )
    }

    private fun findBestMatchingSkill(
        rawGoal: String,
        normalizedGoal: String,
        currentPackage: String,
        skills: List<AgentSkillEntity>
    ): AgentSkillEntity? {
        if (skills.isEmpty()) return null

        // Explicit "Jalankan skill '<name>'" format generated by Orchestrator/UI
        val explicitMatch = Regex("jalankan skill\\s+'([^']+)'", RegexOption.IGNORE_CASE).find(rawGoal)
        if (explicitMatch != null) {
            val named = explicitMatch.groupValues[1].trim()
            skills.firstOrNull { it.name.equals(named, ignoreCase = true) }?.let { return it }
        }

        val goalTokens = tokenize(normalizedGoal)
        var best: AgentSkillEntity? = null
        var bestScore = 0

        for (skill in skills) {
            val nameNorm = normalizeText(skill.name)
            val triggerNorm = normalizeText(skill.triggerPhrase)
            var score = 0

            if (nameNorm.isNotBlank() && (normalizedGoal == nameNorm || normalizedGoal.contains(nameNorm))) {
                score += 60
            }
            if (triggerNorm.isNotBlank() && (normalizedGoal == triggerNorm || normalizedGoal.contains(triggerNorm))) {
                score += 80
            }
            val triggerTokens = tokenize(triggerNorm) + tokenize(nameNorm)
            val overlap = triggerTokens.count { it.length >= 3 && it in goalTokens }
            if (overlap >= 2) {
                score += overlap * 18
            } else if (overlap == 1 && triggerTokens.size <= 2 && goalTokens.size <= 4) {
                score += 22
            }

            if (score > 0 && skill.targetPackage.isNotBlank() && currentPackage.equals(skill.targetPackage, ignoreCase = true)) {
                score += 10
            }
            if (score > bestScore) {
                bestScore = score
                best = skill
            }
        }
        return if (bestScore >= 36) best else null
    }

    private fun parseOfflineSystemControl(lower: String): Triple<String, String?, String>? {
        val percent = Regex("(\\d{1,3})").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100)
        return when {
            containsAnyPhrase(lower, "naikkan volume", "besarkan volume", "volume naik", "keraskan suara", "tambah volume") ->
                Triple("volume_up", null, "menaikkan volume")
            containsAnyPhrase(lower, "turunkan volume", "kecilkan volume", "volume turun", "pelankan suara", "kurangi volume") ->
                Triple("volume_down", null, "menurunkan volume")
            (lower.contains("volume") || lower.contains("suara")) && percent != null ->
                Triple("volume_set", percent.toString(), "mengatur volume ke $percent persen")
            containsAnyPhrase(lower, "bisukan", "mute", "senyapkan", "heningkan") && !lower.contains("unmute") ->
                Triple("mute", null, "membisukan audio")
            containsAnyPhrase(lower, "nyalakan suara", "unmute", "suara normal", "bunyikan suara") ->
                Triple("unmute", null, "menyalakan suara kembali")
            containsAnyPhrase(lower, "nyalakan senter", "hidupkan senter", "senter on", "lampu senter nyala") ->
                Triple("flashlight_on", null, "menyalakan senter")
            containsAnyPhrase(lower, "matikan senter", "senter off", "lampu senter mati") ->
                Triple("flashlight_off", null, "mematikan senter")
            containsAnyPhrase(lower, "wifi", "wi-fi") ->
                Triple("wifi", null, "membuka pengaturan Wi-Fi")
            containsAnyPhrase(lower, "bluetooth", "pengaturan bt") ->
                Triple("bluetooth", null, "membuka pengaturan Bluetooth")
            containsAnyPhrase(lower, "hotspot", "tethering") ->
                Triple("hotspot", null, "membuka pengaturan Hotspot")
            containsAnyPhrase(lower, "kecerahan", "layar redup", "terangkan layar", "display") ->
                Triple("display", null, "membuka pengaturan layar")
            containsAnyPhrase(lower, "baterai", "aki", "daya") ->
                Triple("battery", null, "membuka status baterai")
            containsAnyPhrase(lower, "pengaturan", "setelan", "settings") ->
                Triple("settings", null, "membuka Setelan perangkat")
            else -> null
        }
    }

    private fun parseOfflineGlobalAction(lower: String): Pair<String, String>? {
        return when {
            lower == "kembali" || lower == "back" || lower == "tombol kembali" ->
                "back" to "Kembali ke layar sebelumnya."
            lower == "beranda" || lower == "home" || lower == "kembali ke beranda" || lower == "ke homescreen" ->
                "home" to "Kembali ke layar utama A.S.U."
            lower == "recent" || lower == "recents" || lower.contains("aplikasi terakhir") ->
                "recents" to "Membuka daftar aplikasi terbaru."
            lower == "panel notifikasi" || lower == "buka panel notifikasi" ->
                "notifications" to "Membuka panel notifikasi."
            lower == "quick settings" || lower == "pengaturan cepat" ->
                "quick_settings" to "Membuka pengaturan cepat."
            else -> null
        }
    }

    private fun normalizeText(input: String): String =
        input.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun tokenize(normalized: String): Set<String> =
        normalized.split(' ').filter { it.isNotBlank() }.toSet()

    private fun containsAnyPhrase(text: String, vararg phrases: String): Boolean =
        phrases.any { phrase -> text.contains(phrase) }

    private fun extractAfterKeywords(raw: String, prefixes: List<String>): String {
        val lower = raw.lowercase()
        for (prefix in prefixes.sortedByDescending { it.length }) {
            val idx = lower.indexOf(prefix.lowercase())
            if (idx >= 0) {
                return raw.substring(idx + prefix.length).trim()
            }
        }
        return ""
    }
}
