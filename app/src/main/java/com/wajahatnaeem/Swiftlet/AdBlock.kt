package com.wajahatnaeem.Swiftlet

import android.content.res.AssetManager
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

object Engine {
    init { System.loadLibrary("swiftblock") }
    external fun build(files: String, resources: String)
    external fun check(url: String, page: String, type: String): String?
    external fun cosmetic(page: String, names: String): String?
    external fun sameSite(a: String, b: String): Boolean
}

object AdBlock {
    class Preset(val name: String, val default: Boolean, val urls: List<String>)
    val PRESETS = listOf(
        Preset("Ads and trackers", true, listOf(
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2020.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2021.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2022.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2023.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2024.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2025.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-2026.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters-general.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/badware.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/resource-abuse.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/unbreak.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/quick-fixes.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/ubo-link-shorteners.txt",
            "https://easylist.to/easylist/easylist.txt",
            "https://malware-filter.gitlab.io/malware-filter/urlhaus-filter-agh-online.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-unbreak.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-specific.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-social.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-unbreak.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-android-specific.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-sugarcoat.txt",
            "https://easylist.to/easylist/easyprivacy.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/privacy.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-firstparty.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-firstparty-regional.txt",
        )),
        Preset("Cookie notices", true, listOf(
            "https://secure.fanboy.co.nz/fanboy-cookiemonster_ubo.txt",
            "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/annoyances-cookies.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-cookie-specific.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/refs/heads/master/brave-lists/brave-elc-resources.txt",
            "https://raw.githubusercontent.com/brave/adblock-lists/master/brave-lists/brave-cookie-notice-blocker-exceptions.txt",
        )),
        Preset("App promos", true, listOf(
            "https://secure.fanboy.co.nz/fanboy-mobile-notifications.txt",
        )),
    )

    private var started = false
    private var resources = "[]"
    private lateinit var dir: File

    fun load(folder: File, assets: AssetManager, download: Boolean = true) {
        if (started) return
        started = true
        dir = folder
        resources = runCatching { assets.open("resources.json").bufferedReader().use { it.readText() } }.getOrDefault("[]")
        refresh(false, download)
    }

    private fun switches() = File(dir, "switches.txt")

    fun isOn(p: Preset): Boolean =
        lines(switches()).lastOrNull { it.substringBeforeLast('=') == p.name }?.endsWith("=1") ?: p.default

    fun toggle(p: Preset) {
        switches().appendText("${p.name}=${if (isOn(p)) 0 else 1}\n")
        refresh(false)
    }

    private fun lines(f: File) = if (f.exists()) f.readLines().filter { it.isNotBlank() } else emptyList()

    /** Rebuilds the rules, then downloads lists that are old (or all of them when forced). */
    fun refresh(force: Boolean, download: Boolean = true, done: () -> Unit = {}) {
        thread {
            synchronized(this) {
                val remote = (PRESETS.filter { isOn(it) }.flatMap { it.urls })
                    .map { it to File(dir, "list_${it.hashCode()}.txt") }
                fun build() = Engine.build(
                    remote.map { it.second }.filter { it.exists() }.joinToString("\n") { it.path },
                    resources,
                )
                build()
                var changed = false
                // the private window only reads the lists: the main process writes them
                if (download) remote.forEach { (url, file) ->
                    if (force || System.currentTimeMillis() - file.lastModified() > 3 * 86_400_000L) runCatching {
                        val temp = File(dir, file.name + ".new")
                        URL(url).openConnection().apply { connectTimeout = 15000; readTimeout = 30000 }
                            .getInputStream().use { input -> temp.outputStream().use { input.copyTo(it) } }
                        changed = temp.renameTo(file) || changed
                    }
                }
                if (changed) build()
            }
            done()
        }
    }

    fun verdict(url: String, page: String, type: String): String? = Engine.check(url, page, type)

    fun typeOf(accept: String, path: String) = when {
        "text/html" in accept -> "sub_frame"
        "text/css" in accept || path.endsWith(".css") -> "stylesheet"
        accept.startsWith("image/") || Regex("\\.(png|jpe?g|gif|webp|svg)$").containsMatchIn(path) -> "image"
        path.endsWith(".js") -> "script"
        Regex("\\.(mp4|webm|m3u8|mp3)$").containsMatchIn(path) -> "media"
        Regex("\\.(woff2?|ttf)$").containsMatchIn(path) -> "font"
        "json" in accept -> "xmlhttprequest"
        else -> "other"
    }

    const val NAMES = """(function(){var c=new Set(),i=[];document.querySelectorAll('[class],[id]').forEach(function(e){e.classList.forEach(function(n){c.add(n)});if(e.id)i.push(e.id)});return [Array.from(c),i]})()"""

    fun script(page: String, names: String = "[[],[]]"): String {
        val found = org.json.JSONObject(Engine.cosmetic(page, names) ?: return "")
        val hide = found.getJSONArray("hide")
        val css = (0 until hide.length()).joinToString("\n") { "${hide.getString(it)}{display:none!important}" }
        val quoted = org.json.JSONObject.quote(css)
        return """(function(){
            var s=document.getElementById('__swiftcss')||document.createElement('style');s.id='__swiftcss';s.textContent=$quoted;
            (document.head||document.documentElement).appendChild(s);
            if(window.__swift)return;window.__swift=1;
            try{${found.getString("script")}}catch(e){}})();"""
    }
}
