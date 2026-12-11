package iecxiv.cronmaster

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class UpdateState { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY, ERROR }

class UpdateViewModel(app: Application): AndroidViewModel(app) {
    private val prefs=app.getSharedPreferences("updates",0)
    private val client=OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(60,TimeUnit.SECONDS).build()
    private var apkUrl=""
    private var apkFile: File?=null
    var auto by mutableStateOf(prefs.getBoolean("auto",true))
        private set
    var state by mutableStateOf(UpdateState.IDLE)
        private set
    var latestVersion by mutableStateOf("")
        private set
    var releaseUrl by mutableStateOf(REPOSITORY_URL+"/releases")
        private set
    var progress by mutableStateOf(-1f)
        private set
    var error by mutableStateOf("")
        private set
    val currentVersion: String get()=try {
        getApplication<Application>().let { it.packageManager.getPackageInfo(it.packageName,0).versionName }.orEmpty()
    } catch(_: Exception) { "" }

    fun updateAuto(value: Boolean) { auto=value; prefs.edit().putBoolean("auto",value).apply() }

    fun autoCheckIfDue(onFound: ((String) -> Unit)?=null) {
        if(!auto || state!=UpdateState.IDLE) return
        if(System.currentTimeMillis()-prefs.getLong("last_check",0L)<CHECK_INTERVAL_MS) return
        check(false,onFound)
    }

    fun check(manual: Boolean=true,onFound: ((String) -> Unit)?=null) {
        if(state==UpdateState.CHECKING || state==UpdateState.DOWNLOADING) return
        state=UpdateState.CHECKING; error=""
        viewModelScope.launch {
            try {
                val release=withContext(Dispatchers.IO) { fetchLatest() }
                prefs.edit().putLong("last_check",System.currentTimeMillis()).apply()
                val tag=release.optString("tag_name")
                latestVersion=tag.removePrefix("v")
                releaseUrl=release.optString("html_url").ifBlank { REPOSITORY_URL+"/releases" }
                apkUrl=release.optJSONArray("assets")?.let { assets ->
                    (0 until assets.length()).map { assets.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk",true) }?.optString("browser_download_url")
                }.orEmpty()
                if(isNewer(latestVersion,currentVersion)) { state=UpdateState.AVAILABLE; onFound?.invoke(latestVersion) }
                else state=UpdateState.UP_TO_DATE
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) {
                if(manual) { error=e.message ?: e.javaClass.simpleName; state=UpdateState.ERROR } else state=UpdateState.IDLE
            }
        }
    }

    fun download() {
        if(state!=UpdateState.AVAILABLE && state!=UpdateState.ERROR) return
        if(!apkUrl.startsWith("https://github.com/iecxiv/cronmaster-android/")) { error="APK"; state=UpdateState.ERROR; return }
        state=UpdateState.DOWNLOADING; progress=-1f; error=""
        viewModelScope.launch {
            try {
                val file=withContext(Dispatchers.IO) { downloadApk() }
                apkFile=file; state=UpdateState.READY
            } catch(e: CancellationException) { throw e }
            catch(e: Exception) { error=e.message ?: e.javaClass.simpleName; state=UpdateState.ERROR }
        }
    }

    fun install(context: Context) {
        val file=apkFile?.takeIf { it.exists() } ?: run { state=UpdateState.AVAILABLE; return }
        if(!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        try {
            val uri=FileProvider.getUriForFile(context,context.packageName+".updates",file)
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch(e: Exception) { error=e.message ?: e.javaClass.simpleName; state=UpdateState.ERROR }
    }

    private fun fetchLatest(): JSONObject {
        val request=Request.Builder().url(API_LATEST).header("Accept","application/vnd.github+json").build()
        client.newCall(request).execute().use { response ->
            if(!response.isSuccessful) throw IllegalStateException("HTTP "+response.code)
            return JSONObject(checkNotNull(response.body).string())
        }
    }

    private fun downloadApk(): File {
        val dir=File(getApplication<Application>().cacheDir,"updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target=File(dir,"cronmaster-"+latestVersion+".apk")
        val tmp=File(dir,target.name+".part")
        client.newCall(Request.Builder().url(apkUrl).build()).execute().use { response ->
            if(!response.isSuccessful) throw IllegalStateException("HTTP "+response.code)
            val body=checkNotNull(response.body)
            val total=body.contentLength()
            var read=0L
            body.byteStream().use { input ->
                tmp.outputStream().use { output ->
                    val buffer=ByteArray(32*1024)
                    while(true) {
                        val n=input.read(buffer)
                        if(n<0) break
                        output.write(buffer,0,n); read+=n
                        if(total>0) progress=read.toFloat()/total
                    }
                }
            }
        }
        if(!tmp.renameTo(target)) throw IllegalStateException("rename")
        return target
    }

    companion object {
        const val REPOSITORY_URL="https://github.com/iecxiv/cronmaster-android"
        private const val API_LATEST="https://api.github.com/repos/iecxiv/cronmaster-android/releases/latest"
        private const val CHECK_INTERVAL_MS=24L*60*60*1000

        internal fun isNewer(remote: String,local: String): Boolean {
            fun parts(v: String)=v.removePrefix("v").split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
            val a=parts(remote); val b=parts(local)
            for(i in 0 until maxOf(a.size,b.size)) {
                val x=a.getOrElse(i) {0}; val y=b.getOrElse(i) {0}
                if(x!=y) return x>y
            }
            return false
        }
    }
}
