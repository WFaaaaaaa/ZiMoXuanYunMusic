package com.youyun.zymusic

import android.content.Context
import android.net.wifi.WifiManager
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.URL

object Dlna {
    data class Device(
        val name: String,
        val location: String,
        val controlUrl: String,
        val serviceType: String,
        val renderingControlUrl: String = "",
        val renderingServiceType: String = ""
    )

    @Volatile var connected: Device? = null
        private set

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun tagValue(xml: String, tag: String): String {
        val match = Regex("<(?:[^:>]+:)?$tag[^>]*>([\\s\\S]*?)</(?:[^:>]+:)?$tag>")
            .find(xml) ?: return ""
        return match.groupValues[1].trim()
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'")
    }

    fun discover(context: Context, timeoutMs: Int = 3500): List<Device> {
        val wifi = context.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("zymusic-dlna")?.apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }
        val locations = linkedSetOf<String>()
        try {
            val socket = MulticastSocket()
            socket.soTimeout = 700
            val targets = listOf(
                "urn:schemas-upnp-org:service:AVTransport:1",
                "urn:schemas-upnp-org:device:MediaRenderer:1"
            )
            val address = InetAddress.getByName("239.255.255.250")
            targets.forEach { target ->
                val request = "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 2\r\n" +
                    "ST: $target\r\n\r\n"
                val bytes = request.toByteArray(Charsets.UTF_8)
                repeat(2) {
                    runCatching {
                        socket.send(DatagramPacket(bytes, bytes.size, address, 1900))
                    }
                }
            }
            val deadline = System.currentTimeMillis() + timeoutMs
            val buffer = ByteArray(8192)
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                val received = runCatching { socket.receive(packet); true }.getOrDefault(false)
                if (!received) continue
                val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                Regex("(?im)^LOCATION:\\s*(\\S+)").find(text)?.groupValues?.get(1)
                    ?.let { locations.add(it.trim()) }
            }
            runCatching { socket.close() }
        } catch (error: Throwable) {
            AppLog.error(AppLog.SYSTEM, "dlna_discover_failed", error)
        } finally {
            runCatching { if (lock?.isHeld == true) lock.release() }
        }
        val devices = locations.mapNotNull { location ->
            runCatching { describe(location) }.getOrNull()
        }.distinctBy { it.controlUrl }
        AppLog.event(AppLog.SYSTEM, "dlna_discover", "found" to devices.size,
            "names" to devices.joinToString(",") { it.name })
        return devices
    }

    private fun describe(location: String): Device? {
        val conn = URL(location).openConnection() as HttpURLConnection
        conn.connectTimeout = 4000
        conn.readTimeout = 4000
        val xml = try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
        } finally {
            conn.disconnect()
        }
        if (xml.isBlank()) return null
        val serviceBlocks = Regex("<service>[\\s\\S]*?</service>").findAll(xml)
            .map { it.value }.toList()
        val avTransport = serviceBlocks.firstOrNull {
            tagValue(it, "serviceType").contains("AVTransport")
        } ?: return null
        val serviceType = tagValue(avTransport, "serviceType")
            .ifBlank { "urn:schemas-upnp-org:service:AVTransport:1" }
        val controlPath = tagValue(avTransport, "controlURL")
        if (controlPath.isBlank()) return null
        val urlBase = tagValue(xml, "URLBase").ifBlank { location }
        val controlUrl = URL(URL(urlBase), controlPath).toString()
        val rendering = serviceBlocks.firstOrNull {
            tagValue(it, "serviceType").contains("RenderingControl")
        }
        val renderingPath = rendering?.let { tagValue(it, "controlURL") }.orEmpty()
        val renderingUrl = if (renderingPath.isBlank()) ""
            else URL(URL(urlBase), renderingPath).toString()
        val renderingType = rendering?.let { tagValue(it, "serviceType") }
            ?.ifBlank { "urn:schemas-upnp-org:service:RenderingControl:1" }.orEmpty()
        val name = tagValue(xml, "friendlyName").ifBlank { URL(location).host }
        return Device(name, location, controlUrl, serviceType, renderingUrl, renderingType)
    }

    private fun soapText(controlUrl: String, serviceType: String,
                         action: String, body: String): Pair<Int, String> {
        val envelope = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"$serviceType\">$body</u:$action></s:Body></s:Envelope>"
        val conn = URL(controlUrl).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
        conn.setRequestProperty("SOAPAction", "\"$serviceType#$action\"")
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(envelope) }
            val code = conn.responseCode
            val text = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            return code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun soap(device: Device, action: String, body: String): Int =
        soapText(device.controlUrl, device.serviceType, action, body).first

    private fun renderingSoap(device: Device, action: String,
                              body: String): Pair<Int, String> {
        if (device.renderingControlUrl.isBlank() ||
            device.renderingServiceType.isBlank()) return -1 to ""
        return runCatching {
            soapText(device.renderingControlUrl, device.renderingServiceType, action, body)
        }.getOrDefault(-1 to "")
    }

    fun getVolume(device: Device): Int {
        val (code, text) = renderingSoap(device, "GetVolume",
            "<InstanceID>0</InstanceID><Channel>Master</Channel>")
        val volume = if (code in 200..299)
            tagValue(text, "CurrentVolume").toIntOrNull() ?: -1 else -1
        AppLog.event(AppLog.SYSTEM, "dlna_get_volume", "device" to device.name,
            "http" to code, "volume" to volume)
        return volume
    }

    fun setVolume(device: Device, volume: Int): Boolean {
        val target = volume.coerceIn(0, 100)
        val (code, _) = renderingSoap(device, "SetVolume",
            "<InstanceID>0</InstanceID><Channel>Master</Channel>" +
                "<DesiredVolume>$target</DesiredVolume>")
        AppLog.event(AppLog.SYSTEM, "dlna_set_volume", "device" to device.name,
            "http" to code, "volume" to target)
        return code in 200..299
    }

    fun getMute(device: Device): Boolean? {
        val (code, text) = renderingSoap(device, "GetMute",
            "<InstanceID>0</InstanceID><Channel>Master</Channel>")
        if (code !in 200..299) return null
        val value = tagValue(text, "CurrentMute").trim().lowercase()
        return value == "1" || value == "true"
    }

    fun setMute(device: Device, mute: Boolean): Boolean {
        val (code, _) = renderingSoap(device, "SetMute",
            "<InstanceID>0</InstanceID><Channel>Master</Channel>" +
                "<DesiredMute>${if (mute) 1 else 0}</DesiredMute>")
        AppLog.event(AppLog.SYSTEM, "dlna_set_mute", "device" to device.name,
            "http" to code, "mute" to mute)
        return code in 200..299
    }

    private fun formatRelTime(positionMs: Long): String {
        val totalSec = (positionMs.coerceAtLeast(0L) / 1000L)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val sec = totalSec % 60
        return "%d:%02d:%02d".format(h, m, sec)
    }

    /** Returns transport state to relative position ms, or null when the renderer does not answer. */
    fun positionInfo(): Pair<String, Long>? {
        val device = connected ?: return null
        val (tCode, tText) = runCatching {
            soapText(device.controlUrl, device.serviceType, "GetTransportInfo",
                "<InstanceID>0</InstanceID>")
        }.getOrDefault(-1 to "")
        val (pCode, pText) = runCatching {
            soapText(device.controlUrl, device.serviceType, "GetPositionInfo",
                "<InstanceID>0</InstanceID>")
        }.getOrDefault(-1 to "")
        if (tCode !in 200..299 && pCode !in 200..299) return null
        val state = tagValue(tText, "CurrentTransportState").trim().uppercase()
        val rel = tagValue(pText, "RelTime").trim()
        val parts = rel.split(":").mapNotNull { it.toLongOrNull() }
        val posMs = if (parts.size == 3) (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L else -1L
        return state to posMs
    }

    fun seek(positionMs: Long): Boolean {
        val device = connected ?: return false
        val body = "<InstanceID>0</InstanceID><Unit>REL_TIME</Unit>" +
            "<Target>${formatRelTime(positionMs)}</Target>"
        val code = runCatching { soap(device, "Seek", body) }.getOrDefault(-1)
        AppLog.event(AppLog.SYSTEM, "dlna_seek", "device" to device.name,
            "positionMs" to positionMs, "http" to code)
        return code in 200..299
    }

    fun disconnect() {
        connected = null
    }

    fun cast(device: Device, url: String, title: String, artist: String,
             album: String, coverUrl: String, positionMs: Long = 0L,
             startPaused: Boolean = false): Boolean {
        val castStartedAt = System.currentTimeMillis()
        val metadata = "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" " +
            "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
            "xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
            "<item id=\"zymusic-1\" parentID=\"0\" restricted=\"1\">" +
            "<dc:title>${xmlEscape(title)}</dc:title>" +
            "<dc:creator>${xmlEscape(artist)}</dc:creator>" +
            "<upnp:artist>${xmlEscape(artist)}</upnp:artist>" +
            "<upnp:album>${xmlEscape(album)}</upnp:album>" +
            (if (coverUrl.isNotBlank())
                "<upnp:albumArtURI>${xmlEscape(coverUrl)}</upnp:albumArtURI>" else "") +
            "<upnp:class>object.item.audioItem.musicTrack</upnp:class>" +
            "<res protocolInfo=\"http-get:*:audio/*:*\">${xmlEscape(url)}</res>" +
            "</item></DIDL-Lite>"
        val setCode = soap(device, "SetAVTransportURI",
            "<InstanceID>0</InstanceID><CurrentURI>${xmlEscape(url)}</CurrentURI>" +
                "<CurrentURIMetaData>${xmlEscape(metadata)}</CurrentURIMetaData>")
        if (setCode !in 200..299) {
            AppLog.event(AppLog.SYSTEM, "dlna_cast_failed", "device" to device.name,
                "stage" to "SetAVTransportURI", "http" to setCode, "title" to title)
            return false
        }
        val playCode = soap(device, "Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")
        val ok = playCode in 200..299
        if (ok) connected = device
        var seekOk = true
        val targetMs = positionMs + if (startPaused) 0L
            else (System.currentTimeMillis() - castStartedAt)
        if (ok && targetMs > 1500L) {
            seekOk = seek(targetMs)
            if (!seekOk) {
                runCatching { Thread.sleep(800L) }
                seekOk = seek(targetMs + if (startPaused) 0L else 800L)
            }
        }
        if (ok && startPaused) {
            runCatching { soap(device, "Pause", "<InstanceID>0</InstanceID>") }
        }
        AppLog.event(AppLog.SYSTEM, if (ok) "dlna_cast" else "dlna_cast_failed",
            "device" to device.name, "stage" to "Play", "http" to playCode,
            "title" to title, "positionMs" to targetMs, "seekOk" to seekOk,
            "startPaused" to startPaused)
        return ok
    }

    fun control(action: String): Boolean {
        val device = connected ?: return false
        val body = when (action) {
            "Play" -> "<InstanceID>0</InstanceID><Speed>1</Speed>"
            else -> "<InstanceID>0</InstanceID>"
        }
        val code = runCatching { soap(device, action, body) }.getOrDefault(-1)
        AppLog.event(AppLog.SYSTEM, "dlna_control", "device" to device.name,
            "action" to action, "http" to code)
        if (action == "Stop" && code in 200..299) connected = null
        return code in 200..299
    }
}
