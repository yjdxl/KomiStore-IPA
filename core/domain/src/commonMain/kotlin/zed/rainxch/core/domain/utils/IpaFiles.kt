package zed.rainxch.core.domain.utils

private const val IPA_SUFFIX = ".ipa"
private const val HEX_DIGITS = "0123456789ABCDEF"

fun isIpaFileName(name: String): Boolean = name.trim().lowercase().endsWith(IPA_SUFFIX)

fun encodePathSegment(segment: String): String =
    buildString {
        for (byte in segment.encodeToByteArray()) {
            val value = byte.toInt() and 0xFF
            val isUnreserved =
                value in 'A'.code..'Z'.code ||
                    value in 'a'.code..'z'.code ||
                    value in '0'.code..'9'.code ||
                    value == '-'.code ||
                    value == '.'.code ||
                    value == '_'.code ||
                    value == '~'.code
            if (isUnreserved) {
                append(value.toChar())
            } else {
                append('%')
                append(HEX_DIGITS[value shr 4])
                append(HEX_DIGITS[value and 0x0F])
            }
        }
    }

fun encodePathSegments(path: String): String =
    path.split('/').filter { it.isNotEmpty() }.joinToString("/") { encodePathSegment(decodePathSegment(it)) }

fun decodePathSegment(segment: String): String {
    if ('%' !in segment) return segment
    val bytes = ArrayList<Byte>(segment.length)
    var index = 0
    while (index < segment.length) {
        val char = segment[index]
        if (char == '%' && index + 2 < segment.length) {
            val high = segment[index + 1].digitToIntOrNull(16)
            val low = segment[index + 2].digitToIntOrNull(16)
            if (high != null && low != null) {
                bytes.add(((high shl 4) or low).toByte())
                index += 3
                continue
            }
        }
        bytes.addAll(char.toString().encodeToByteArray().toList())
        index++
    }
    return bytes.toByteArray().decodeToString()
}

fun ipaFileNameFromUrl(url: String): String? {
    val withoutSuffix = url.substringBefore('#').substringBefore('?')
    val lastSegment = withoutSuffix.trimEnd('/').substringAfterLast('/')
    if (lastSegment.isBlank()) return null
    val decoded = decodePathSegment(lastSegment)
    return if (isIpaFileName(decoded)) decoded else null
}

fun githubRawFileUrl(
    owner: String,
    repo: String,
    branch: String,
    path: String,
): String {
    val cleanPath = path.trim().trimStart('/').removePrefix("./")
    val encodedBranch = branch.split('/').filter { it.isNotEmpty() }.joinToString("/") { encodePathSegment(decodePathSegment(it)) }
    val encodedPath =
        cleanPath
            .split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { encodePathSegment(decodePathSegment(it)) }
    return "https://github.com/$owner/$repo/raw/$encodedBranch/$encodedPath"
}

fun resolveIpaDownloadUrl(
    rawLink: String,
    owner: String,
    repo: String,
    defaultBranch: String,
): String? {
    var link =
        rawLink
            .trim()
            .trim('<', '>')
            .trim('"', '\'')
            .trim()
    if (link.isEmpty()) return null
    val lower = link.lowercase()
    if (lower.startsWith("#") ||
        lower.startsWith("mailto:") ||
        lower.startsWith("javascript:") ||
        lower.startsWith("data:") ||
        lower.startsWith("tel:")
    ) {
        return null
    }
    if (link.startsWith("//")) link = "https:$link"

    if (link.startsWith("http://") || link.startsWith("https://")) {
        val pathPart = link.substringBefore('#').substringBefore('?')
        if (ipaFileNameFromUrl(pathPart) == null) return null
        return normalizeGithubBlobUrl(link)
    }

    val relative = link.substringBefore('#').substringBefore('?').trimStart('/').removePrefix("./")
    if (relative.isEmpty() || relative.contains("..")) return null
    if (!isIpaFileName(relative)) return null
    return githubRawFileUrl(owner, repo, defaultBranch, relative)
}

fun normalizeGithubBlobUrl(url: String): String {
    val withoutScheme = url.substringAfter("://")
    val host = withoutScheme.substringBefore('/').lowercase()
    if (host != "github.com" && host != "www.github.com") return url
    val path = withoutScheme.substringAfter('/', "")
    val segments = path.split('/')
    if (segments.size >= 5 && segments[2] == "blob") {
        return "https://github.com/" + segments.take(2).joinToString("/") + "/raw/" + segments.drop(3).joinToString("/")
    }
    return url
}

private val markdownLinkRegex = Regex("""\[[^\]]*]\(\s*<?([^)\s>]+)>?(?:\s+"[^"]*")?\s*\)""")
private val htmlHrefRegex = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val bareUrlRegex = Regex("""https?://[^\s<>"')\]}]+""")

fun extractIpaLinksFromMarkdown(
    markdown: String,
    owner: String,
    repo: String,
    defaultBranch: String,
): List<String> {
    val rawLinks = ArrayList<String>()
    markdownLinkRegex.findAll(markdown).forEach { rawLinks.add(it.groupValues[1]) }
    htmlHrefRegex.findAll(markdown).forEach { rawLinks.add(it.groupValues[1]) }
    bareUrlRegex.findAll(markdown).forEach { match ->
        val cleaned = match.value.trimEnd('.', ',', ';', ':', '!', '?')
        rawLinks.add(cleaned)
    }
    val seen = LinkedHashSet<String>()
    for (rawLink in rawLinks) {
        val resolved = resolveIpaDownloadUrl(rawLink, owner, repo, defaultBranch) ?: continue
        seen.add(resolved)
    }
    return seen.toList()
}