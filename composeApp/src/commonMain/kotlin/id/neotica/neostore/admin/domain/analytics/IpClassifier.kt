package id.neotica.neostore.admin.domain.analytics

fun isLocalOrPrivateIp(rawIp: String): Boolean {
    val ip = normalizeIp(rawIp)
    if (ip.isEmpty()) return false
    return if (ip.contains(':')) isLocalOrPrivateIpv6(ip) else isLocalOrPrivateIpv4(ip)
}

fun isValidIp(rawIp: String): Boolean {
    val ip = normalizeIp(rawIp)
    if (ip.isEmpty()) return false
    return if (ip.contains(':')) isValidIpv6(ip) else parseIpv4(ip) != null
}

fun extractPrimaryIp(rawIp: String?): String? {
    if (rawIp.isNullOrBlank()) return null
    val tokens = rawIp.split(IP_SPLIT_REGEX)
        .map { normalizeIp(it.trim().trim('"').trim('\'')) }
        .filter { it.isNotEmpty() && isValidIp(it) }
    if (tokens.isEmpty()) return null
    return tokens.firstOrNull { !isLocalOrPrivateIp(it) } ?: tokens.first()
}

private val IP_SPLIT_REGEX = Regex("[,;\\s]+")

private fun normalizeIp(rawIp: String): String =
    rawIp.trim()
        .removeSurrounding("[", "]")
        .substringBefore('%')
        .lowercase()

private fun parseIpv4(ip: String): IntArray? {
    val parts = ip.split('.')
    if (parts.size != 4) return null
    val octets = IntArray(4)
    for ((index, part) in parts.withIndex()) {
        if (part.isEmpty() || part.length > 3 || part.any { !it.isDigit() }) return null
        val value = part.toIntOrNull() ?: return null
        if (value !in 0..255) return null
        octets[index] = value
    }
    return octets
}

private fun isLocalOrPrivateIpv4(ip: String): Boolean {
    val octets = parseIpv4(ip) ?: return false
    val a = octets[0]
    val b = octets[1]
    return when {
        a == 0 -> true
        a == 10 -> true
        a == 127 -> true
        a == 100 && b in 64..127 -> true
        a == 169 && b == 254 -> true
        a == 172 && b in 16..31 -> true
        a == 192 && b == 168 -> true
        a >= 224 -> true
        else -> false
    }
}

private fun isValidIpv6(ip: String): Boolean {
    if (!ip.contains(':') || ip.length > 45) return false
    val groups = ip.split("::")
    if (groups.size > 2) return false
    val parts = groups.flatMap { group ->
        if (group.isEmpty()) emptyList() else group.split(':')
    }
    if (groups.size == 1 && parts.size != 8) return false
    if (groups.size == 2 && parts.size > 7) return false
    return parts.all { part ->
        if (part.contains('.')) {
            parseIpv4(part) != null
        } else {
            part.length in 1..4 && part.all { it in '0'..'9' || it in 'a'..'f' }
        }
    }
}

private fun isLocalOrPrivateIpv6(ip: String): Boolean {
    val mapped = ip.substringAfter("::ffff:", "")
    if (mapped.isNotEmpty()) return isLocalOrPrivateIpv4(mapped)
    if (ip == "::" || ip == "::1" || ip == "0:0:0:0:0:0:0:0" || ip == "0:0:0:0:0:0:0:1") return true

    val firstGroup = ip.substringBefore(':')
    if (firstGroup.isEmpty()) return false
    val first = firstGroup.toIntOrNull(16) ?: return false
    return when {
        first and 0xFFC0 == 0xFE80 -> true
        first and 0xFE00 == 0xFC00 -> true
        first and 0xFF00 == 0xFF00 -> true
        else -> false
    }
}
