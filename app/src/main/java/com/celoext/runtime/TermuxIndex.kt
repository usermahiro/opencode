package com.celoext.runtime

/** One entry of a Termux apt index (the `Packages` file). */
data class TermuxPkg(val name: String, val version: String, val path: String, val sha256: String)

/**
 * Reads the Termux repo index so a package whose pinned build was removed (Termux keeps only the
 * latest build of each package) can still be installed. The index comes over HTTPS from the same
 * hosts the .deb files do; the .deb is then checked against the sha-256 listed in it.
 */
object TermuxIndex {
    private const val INDEX_PATH = "dists/stable/main/binary-aarch64/Packages"

    /** Parses the stanzas of a `Packages` file, keyed by package name. */
    fun parse(text: String): Map<String, TermuxPkg> {
        val out = HashMap<String, TermuxPkg>()
        for (block in text.split(Regex("\\r?\\n\\r?\\n"))) {
            var name: String? = null
            var version: String? = null
            var file: String? = null
            var sha: String? = null
            for (line in block.lineSequence()) {
                when {
                    line.startsWith("Package: ") -> name = line.removePrefix("Package: ").trim()
                    line.startsWith("Version: ") -> version = line.removePrefix("Version: ").trim()
                    line.startsWith("Filename: ") -> file = line.removePrefix("Filename: ").trim().removePrefix("./")
                    line.startsWith("SHA256: ") -> sha = line.removePrefix("SHA256: ").trim().lowercase()
                }
            }
            if (name != null && version != null && file != null && sha != null) {
                out[name] = TermuxPkg(name, version, file, sha)
            }
        }
        return out
    }

    /** Downloads the index from the first host that answers. */
    fun fetch(hosts: List<String>): Map<String, TermuxPkg> {
        var last: Exception? = null
        for (host in hosts) {
            try {
                val index = parse(Downloader.getText("$host/$INDEX_PATH"))
                if (index.isNotEmpty()) return index
            } catch (e: Exception) {
                last = e
            }
        }
        throw IllegalStateException("Termux repo index unavailable: ${last?.message}")
    }
}
