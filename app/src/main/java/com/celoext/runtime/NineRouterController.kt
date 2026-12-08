package com.celoext.runtime

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import com.celoext.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Runs the 9Router gateway (https://github.com/decolua/9router) natively using the same
 * Termux bionic `bun` runtime as OpenCode — no Ubuntu rootfs and no proot required.
 */
class NineRouterController(
    private val app: Application,
    val paths: RuntimePaths,
    private val prefs: Prefs,
) {
    companion object {
        const val DEFAULT_PORT = 20128
        const val REGISTRY = "https://registry.npmjs.org/9router/latest"
    }

    private val bunBin: File get() = File(paths.nativeBin, "bun")
    private val appDir: File get() = File(paths.nativeHome, ".9router-app")
    private val dataDir: File get() = File(paths.nativeHome, ".9router")
    private val serverJs: File get() = File(appDir, "custom-server.js")

    val state = MutableStateFlow<NineRouterState>(
        if (installed()) NineRouterState.Stopped else NineRouterState.NotInstalled
    )

    /** Both halves must exist: native bun and the unpacked 9Router app. */
    fun installed(): Boolean = bunBin.isFile && serverJs.isFile
    val log = MutableStateFlow<List<String>>(emptyList())

    @Volatile private var process: Process? = null
    @Volatile private var stopRequested = false
    @Volatile private var installing = false

    fun logLine(s: String) {
        android.util.Log.w("Celo9R", s)
        log.update { (it + s).takeLast(600) }
    }

    val port: Int get() = prefs.ninerouterPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: DEFAULT_PORT
    val url: String get() = "http://127.0.0.1:$port"
    val dashboardUrl: String get() = "$url/dashboard"
    val baseUrlV1: String get() = "$url/v1"

    val password: String get() = prefs.ninerouterPassword
    val jwtSecret: String get() = prefs.ninerouterJwt

    private fun nativeEnv(extra: Map<String, String> = emptyMap()): Map<String, String> = buildMap {
        put("HOME", paths.nativeHome.path)
        put("TMPDIR", paths.tmp.path)
        put("PATH", "${paths.nativeBin.path}:/system/bin:/system/xbin")
        put("LD_LIBRARY_PATH", "${paths.nativeLib.path}:${paths.nativeDir}")
        put("SSL_CERT_FILE", File(paths.nativeUsr, "data/data/com.termux/files/usr/etc/tls/cert.pem").path)
        putAll(extra)
    }

    // ---------- install ----------

    /** Downloads and unpacks the 9Router npm package natively (uses native bun). */
    suspend fun install(onLine: (String) -> Unit = {}): Boolean = withContext(Dispatchers.IO) {
        if (installing) return@withContext false
        installing = true
        try {
            if (!bunBin.isFile) {
                error("Native runtime (bun) is not installed yet — install OpenCode runtime first")
            }
            state.value = NineRouterState.Installing("Downloading 9Router")
            val meta = org.json.JSONObject(Downloader.getText(REGISTRY))
            val version = meta.optString("version", "?")
            val dist = meta.getJSONObject("dist")
            val integrity = dist.optString("integrity")
            val nrTgz = File(paths.downloads, "9router-$version.tgz")
            Downloader.fetch(dist.getString("tarball"), nrTgz, null) { d, t ->
                state.value = NineRouterState.Installing("Downloading 9Router", frac(d, t), mb(d, t))
            }
            if (integrity.isNotBlank() && !sha512Matches(nrTgz, integrity)) {
                nrTgz.delete()
                error("The 9Router download does not match its published checksum")
            }
            onLine("9Router: $version")

            state.value = NineRouterState.Installing("Unpacking 9Router")
            val nrTmp = File(paths.downloads, "nr-extract")
            nrTmp.deleteRecursively()
            TarExtractor.extract(nrTgz, nrTmp) { d, t ->
                state.value = NineRouterState.Installing("Unpacking 9Router", frac(d, t))
            }
            val appSrc = File(nrTmp, "package/app")
            if (!appSrc.isDirectory) error("The 9router package has no app/ directory")
            appDir.parentFile?.mkdirs()
            appDir.deleteRecursively()
            if (!appSrc.renameTo(appDir)) {
                appSrc.copyRecursively(appDir, overwrite = true)
                if (!serverJs.isFile) error("Could not copy 9Router app into native storage")
                appSrc.deleteRecursively()
            }
            nrTmp.deleteRecursively()
            nrTgz.delete()
            dataDir.mkdirs()

            state.value = NineRouterState.Installing("Checking native bun")
            val out = StringBuilder()
            val code = runNative(listOf(bunBin.path, "--version"), timeoutSec = 30) { out.appendLine(it); onLine(it) }
            val bunVer = out.toString().trim()
            if (code != 0 || bunVer.isBlank()) {
                error("Native bun failed to start (exit $code): ${bunVer.takeLast(200)}")
            }
            prefs.ninerouterVersion = "9router $version · bun $bunVer"
            logLine("Installed 9Router $version natively with bun $bunVer")
            state.value = NineRouterState.Stopped
            true
        } catch (e: Throwable) {
            logLine("9Router install failed: ${e.message}")
            state.value = NineRouterState.Crashed(e.message ?: e.javaClass.simpleName)
            false
        } finally {
            installing = false
        }
    }

    private fun sha512Matches(f: File, integrity: String): Boolean {
        if (!integrity.startsWith("sha512-")) return false
        val md = java.security.MessageDigest.getInstance("SHA-512")
        f.inputStream().buffered(1 shl 16).use { input ->
            val buf = ByteArray(1 shl 16)
            while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        val got = android.util.Base64.encodeToString(md.digest(), android.util.Base64.NO_WRAP)
        return got == integrity.removePrefix("sha512-")
    }

    private fun frac(done: Long, total: Long) = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
    private fun mb(done: Long, total: Long) =
        if (total > 0) "%.0f / %.0f MB".format(done / 1e6, total / 1e6) else "%.0f MB".format(done / 1e6)

    // ---------- run ----------

    suspend fun supervise() = withContext(Dispatchers.IO) {
        stopRequested = false
        var failures = 0
        var windowStart = System.currentTimeMillis()
        while (isActive && !stopRequested) {
            state.value = NineRouterState.Starting
            val existing = if (portBusy()) runCatching { healthVersionOrThrow() }.getOrNull() else null
            if (existing != null) {
                logLine("9Router is already running on port $port: using it")
                state.value = NineRouterState.Running(existing)
                var bad0 = 0
                while (isActive && !stopRequested && bad0 < 3) {
                    delay(5_000)
                    bad0 = if (runCatching { healthVersionOrThrow() }.isSuccess) 0 else bad0 + 1
                }
                if (!stopRequested) continue
                break
            }
            killLeftover()
            var waited = 0
            while (isActive && portBusy() && waited < 15_000) { delay(250); waited += 250 }
            if (waited > 0) logLine("Waited ${waited}ms for port $port to be free")
            if (portBusy()) {
                val v = runCatching { healthVersionOrThrow() }.getOrNull()
                if (v != null) {
                    logLine("9Router is already running on port $port: using it")
                    state.value = NineRouterState.Running(v)
                    var bad = 0
                    while (isActive && !stopRequested && bad < 3) {
                        delay(5_000)
                        bad = if (runCatching { healthVersionOrThrow() }.isSuccess) 0 else bad + 1
                    }
                    continue
                }
                logLine("Port $port is still in use by another process.")
                state.value = NineRouterState.Crashed("Port $port is already in use")
                delay(5_000)
                continue
            }
            dataDir.mkdirs()
            val pb = ProcessBuilder(bunBin.path, serverJs.path)
                .directory(appDir)
                .redirectErrorStream(true)
            pb.environment().putAll(
                nativeEnv(
                    mapOf(
                        "PORT" to port.toString(),
                        "HOSTNAME" to "127.0.0.1",
                        "INITIAL_PASSWORD" to password,
                        "JWT_SECRET" to jwtSecret,
                        "DATA_DIR" to dataDir.path,
                        "NODE_ENV" to "production",
                        "NEXT_TELEMETRY_DISABLED" to "1",
                        "NO_UPDATE_NOTIFIER" to "true",
                    )
                )
            )
            val p = try { pb.start() } catch (e: Exception) {
                state.value = NineRouterState.Crashed("Could not start 9Router: ${e.message}")
                return@withContext
            }
            process = p
            val reader = launch {
                runCatching {
                    p.inputStream.bufferedReader().forEachLine {
                        logLine(it)
                        if (it.contains("EADDRINUSE")) { killLeftover(); p.destroy() }
                    }
                }
            }
            try {
                var version: String? = null
                val deadline = System.currentTimeMillis() + 180_000
                while (isActive && p.isAlive && System.currentTimeMillis() < deadline && version == null) {
                    version = try { healthVersionOrThrow() } catch (_: Exception) { null }
                    if (version == null) delay(500)
                }
                if (version != null) {
                    state.value = NineRouterState.Running(version)
                    failures = 0
                } else if (p.isAlive) {
                    logLine("9Router started but never answered on port $port — restarting")
                    p.destroy()
                }
                val dog = launch {
                    var bad = 0
                    while (isActive && p.isAlive) {
                        delay(20_000)
                        val ok = runCatching { kotlinx.coroutines.withTimeout(10_000) { healthVersionOrThrow() } }.isSuccess
                        bad = if (ok) 0 else bad + 1
                        if (bad >= 3) { logLine("9Router stopped answering — restarting"); p.destroy(); break }
                    }
                }
                runInterruptible { p.waitFor() }
                dog.cancel()
            } finally {
                p.destroy()
                if (p.isAlive) { runCatching { p.waitFor(3, TimeUnit.SECONDS) }; if (p.isAlive) p.destroyForcibly() }
                process = null
                reader.cancel()
            }
            if (stopRequested) break
            val code = runCatching { p.exitValue() }.getOrDefault(-1)
            logLine("9Router exited (code $code)")
            val now = System.currentTimeMillis()
            if (now - windowStart > 120_000) { failures = 0; windowStart = now }
            failures++
            state.value = NineRouterState.Crashed("9Router stopped (code $code). Restarting…")
            delay((1500L * failures).coerceAtMost(30_000))
        }
        state.value = NineRouterState.Stopped
    }

    @Volatile var userStopped = false
    val serverAlive get() = process != null

    fun portBusy(): Boolean = try {
        Socket().use { socket -> socket.connect(InetSocketAddress("127.0.0.1", port), 300); true }
    } catch (_: Exception) { false }

    /** Kill leftover native 9Router processes holding the port. */
    fun killLeftover() {
        killPortOwner()
    }

    private fun killPortOwner() {
        val hex = port.toString(16).uppercase().padStart(4, '0')
        val inodes = LinkedHashSet<String>()
        for (f in listOf("/proc/net/tcp", "/proc/net/tcp6")) {
            runCatching {
                File(f).forEachLine { line ->
                    val parts = line.trim().split(Regex("\\s+"))
                    if (parts.size > 9 && parts[1].endsWith(":$hex") && parts[3] == "0A") inodes += parts[9]
                }
            }
        }
        if (inodes.isEmpty()) return
        File("/proc").listFiles { f -> f.isDirectory && f.name.all { it.isDigit() } }?.forEach { proc ->
            proc.listFiles()?.forEach { fd ->
                runCatching {
                    val target = fd.canonicalPath
                    if (inodes.any { target == "socket:[$it]" }) {
                        val pid = proc.name.toIntOrNull() ?: return@forEach
                        runCatching { android.system.Os.kill(pid, android.system.OsConstants.SIGTERM) }
                        runCatching { android.system.Os.kill(pid, android.system.OsConstants.SIGKILL) }
                        logLine("Killed port owner pid=$pid on $port")
                    }
                }
            }
        }
    }

    fun requestStop() {
        stopRequested = true
        process?.destroy()
        Thread { killLeftover() }.apply { isDaemon = true }.start()
    }

    fun restartServer() {
        stopServer()
        Thread {
            var waited = 0
            while (waited < 10_000 && (serverAlive || portBusy())) { Thread.sleep(200); waited += 200 }
            killLeftover()
            startServer()
        }.apply { isDaemon = true }.start()
    }

    fun startServer() {
        val s = state.value
        if (s is NineRouterState.NotInstalled || s is NineRouterState.Installing) return
        if (!bunBin.isFile) {
            logLine("9Router needs the native runtime (bun) first — install it from Settings → Local server")
            return
        }
        userStopped = false
        try {
            ContextCompat.startForegroundService(app, Intent(app, NineRouterService::class.java).setAction(NineRouterService.ACTION_START))
        } catch (e: Throwable) {
            logLine("Could not start the 9Router service: ${e.message}")
            state.value = NineRouterState.Crashed(e.message ?: "Could not start the 9Router service")
        }
    }

    fun stopServer() {
        userStopped = true
        requestStop()
        app.stopService(Intent(app, NineRouterService::class.java))
        if (state.value !is NineRouterState.NotInstalled) state.value = NineRouterState.Stopped
    }

    suspend fun runNative(
        argv: List<String>,
        cwd: File = paths.nativeHome,
        timeoutSec: Long = 120,
        extraEnv: Map<String, String> = emptyMap(),
        onLine: (String) -> Unit = {},
    ): Int = withContext(Dispatchers.IO) {
        val pb = ProcessBuilder(argv).directory(cwd).redirectErrorStream(true)
        pb.environment().putAll(nativeEnv(extraEnv))
        val p = pb.start()
        val rd = launch { runCatching { p.inputStream.bufferedReader().forEachLine { onLine(it); logLine(it) } } }
        val done = try { runInterruptible { p.waitFor(timeoutSec, TimeUnit.SECONDS) } } finally { if (p.isAlive) p.destroyForcibly() }
        if (!done) { rd.cancel(); return@withContext -1 }
        rd.join()
        p.exitValue()
    }

    // ---------- health ----------

    private fun healthVersionOrThrow(): String {
        val c = URL("$url/api/health").openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 5_000; c.readTimeout = 5_000
            c.setRequestProperty("User-Agent", "opencode-mobile")
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            val body = c.inputStream.bufferedReader().use { it.readText() }
            val v = runCatching { org.json.JSONObject(body).optString("version") }.getOrDefault("")
            if (v.isBlank()) "running" else v
        } finally {
            c.disconnect()
        }
    }
}

sealed interface NineRouterState {
    data object NotInstalled : NineRouterState
    data class Installing(val step: String, val progress: Float? = null, val detail: String = "") : NineRouterState
    data object Stopped : NineRouterState
    data object Starting : NineRouterState
    data class Running(val version: String) : NineRouterState
    data class Crashed(val message: String) : NineRouterState
}
