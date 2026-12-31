package com.wajahatnaeem.Swiftlet

import android.net.Uri
import android.util.Log
import android.webkit.WebView
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

internal val LANGUAGES = listOf("en" to "English", "ur" to "Urdu", "hi" to "Hindi", "ar" to "Arabic",
    "fa" to "Persian", "ps" to "Pashto", "pa" to "Punjabi", "bn" to "Bengali", "tr" to "Turkish",
    "zh-CN" to "Chinese", "es" to "Spanish", "fr" to "French", "de" to "German", "ru" to "Russian")

internal fun languageName(code: String) = LANGUAGES.firstOrNull { it.first == code }?.second ?: code

internal enum class Translation { NONE, OFFER, BUSY, DONE, FAILED }

/** Collects the page's text, including text added later, and puts translations back in place. */
private const val SETUP = """(function(){
if(window.__sw)return;
var queue=[],batch=[],saved=new Map();
function wanted(n){var p=n.parentElement;
 return p&&!p.closest('script,style,noscript,textarea,code,pre,[translate=no],[contenteditable=true]')
 &&/\p{L}/u.test(n.nodeValue)&&n.nodeValue!==n.__sw;}
function add(root){
 if(root.nodeType===3){if(wanted(root))queue.push(root);return;}
 var w=document.createTreeWalker(root,NodeFilter.SHOW_TEXT),n;
 while(n=w.nextNode())if(wanted(n))queue.push(n);}
var watch=new MutationObserver(function(list){list.forEach(function(m){
 if(m.type==='characterData')add(m.target);else m.addedNodes.forEach(add);});});
add(document.body);
watch.observe(document.body,{subtree:true,childList:true,characterData:true});
window.__sw={
 pull:function(){batch=[];var size=0;
  while(queue.length&&batch.length<40&&size<2000){var n=queue.shift();
   if(n.isConnected&&wanted(n)){batch.push(n);size+=n.nodeValue.length;}}
  return batch.map(function(n){return n.nodeValue.trim();});},
 put:function(t){batch.forEach(function(n,i){if(t[i]==null)return;var v=n.nodeValue;
   if(!saved.has(n))saved.set(n,v);
   n.__sw=v.match(/^\s*/)[0]+t[i]+v.match(/\s*$/)[0];n.nodeValue=n.__sw;});},
 undo:function(){watch.disconnect();saved.forEach(function(v,n){n.__sw=null;n.nodeValue=v;});delete window.__sw;}
};
})()"""

/** One tab's translation. Every start or stop makes older replies stale. */
internal class Translator(private val web: WebView, private val changed: (Translation) -> Unit) {
    private var job = 0
    private var agent = ""
    /** Why the last request failed, shown in the popup. */
    var error = ""
        private set

    fun start(language: String) {
        stop()
        val mine = job
        agent = web.settings.userAgentString
        changed(Translation.BUSY)
        web.evaluateJavascript(SETUP) { step(mine, language) }
    }

    /** Puts the original text back. */
    fun stop() {
        job++
        web.evaluateJavascript("window.__sw&&window.__sw.undo()", null)
        changed(Translation.NONE)
    }

    /** The old page is gone, so there is nothing to restore. */
    fun reset() {
        job++
        changed(Translation.NONE)
    }

    private fun step(mine: Int, language: String) {
        if (mine != job) return
        web.evaluateJavascript("window.__sw?window.__sw.pull():[]") { answer ->
            if (mine != job) return@evaluateJavascript
            val texts = runCatching { JSONArray(answer) }.getOrNull()
            if (texts == null || texts.length() == 0) {
                changed(Translation.DONE)
                // look again for content that arrived while scrolling
                web.postDelayed({ step(mine, language) }, 1000)
            } else thread {
                val result = runCatching { request(texts, language) }
                    .onFailure {
                        Log.w("Translate", "failed", it)
                        error = "${it.javaClass.simpleName}: ${it.message}".take(120)
                    }.getOrNull()
                web.post {
                    if (mine != job) return@post
                    if (result == null) changed(Translation.FAILED)
                    else web.evaluateJavascript("window.__sw&&window.__sw.put($result)") { step(mine, language) }
                }
            }
        }
    }

    /** Google's unofficial endpoints: they can change or limit requests, so try a second one. */
    private fun request(texts: JSONArray, language: String): JSONArray = try {
        request("translate.googleapis.com", "gtx", texts, language)
    } catch (e: Exception) {
        Log.w("Translate", "first endpoint failed", e)
        request("clients5.google.com", "dict-chrome-ex", texts, language)
    }

    private fun request(host: String, client: String, texts: JSONArray, language: String): JSONArray {
        val body = (0 until texts.length()).joinToString("&") { "q=" + Uri.encode(texts.getString(it)) }
        val link = URL("https://$host/translate_a/t?client=$client&sl=auto&tl=$language&format=text")
        val connection = link.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.doOutput = true
            // the default Android agent names itself a script; send the browser's instead
            connection.setRequestProperty("User-Agent", agent)
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.use { it.write(body.toByteArray()) }
            check(connection.responseCode == 200) { "HTTP ${connection.responseCode} from $host" }
            val reply = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
            val out = JSONArray()
            for (i in 0 until reply.length()) {
                val item = reply.get(i)
                out.put(if (item is JSONArray) item.getString(0) else item.toString())
            }
            check(out.length() == texts.length())
            return out
        } finally {
            connection.disconnect()
        }
    }
}
