package id.neotica.neostore.admin.domain.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IpClassifierTest {

    @Test
    fun detectsPrivateAndNonRoutableIpv4() {
        listOf(
            "10.1.2.3",
            "172.16.0.1",
            "172.31.255.255",
            "192.168.1.1",
            "127.0.0.1",
            "169.254.1.2",
            "100.64.0.1",
            "0.0.0.0",
            "224.0.0.1"
        ).forEach { assertTrue(isLocalOrPrivateIp(it), "expected local: $it") }
    }

    @Test
    fun allowsPublicIpv4() {
        listOf("8.8.8.8", "1.1.1.1", "172.32.0.1", "100.128.0.1", "203.0.113.9")
            .forEach { assertFalse(isLocalOrPrivateIp(it), "expected public: $it") }
    }

    @Test
    fun detectsPrivateIpv6AndMappedIpv4() {
        listOf(
            "::1",
            "::",
            "fe80::1",
            "fc00::1",
            "fd12:3456::1",
            "ff02::1",
            "::ffff:192.168.1.1",
            "[::1]"
        ).forEach { assertTrue(isLocalOrPrivateIp(it), "expected local: $it") }
    }

    @Test
    fun allowsPublicIpv6() {
        listOf("2001:4860:4860::8888", "::ffff:8.8.8.8")
            .forEach { assertFalse(isLocalOrPrivateIp(it), "expected public: $it") }
    }

    @Test
    fun validatesIpAddresses() {
        assertTrue(isValidIp("8.8.8.8"))
        assertTrue(isValidIp("2001:db8::1"))
        assertTrue(isValidIp("::ffff:192.168.1.1"))
        assertFalse(isValidIp("999.1.1.1"))
        assertFalse(isValidIp("1.2.3"))
        assertFalse(isValidIp("not-an-ip"))
        assertFalse(isValidIp(""))
    }

    @Test
    fun extractsPrimaryIpFromForwardedList() {
        assertEquals("77.222.99.183", extractPrimaryIp("77.222.99.183, 127.0.0.1"))
        assertEquals("77.222.99.183", extractPrimaryIp("127.0.0.1, 77.222.99.183"))
        assertEquals("77.222.99.183", extractPrimaryIp("127.0.0.1, 10.0.0.1, 77.222.99.183, 127.0.0.1"))
        assertEquals("8.8.8.8", extractPrimaryIp("unknown, 8.8.8.8"))
        assertEquals("2001:4860:4860::8888", extractPrimaryIp("2001:4860:4860::8888, 10.0.0.1"))
    }

    @Test
    fun extractsSingleAndLocalOnlyIps() {
        assertEquals("8.8.8.8", extractPrimaryIp(" 8.8.8.8 "))
        assertEquals("8.8.8.8", extractPrimaryIp("\"8.8.8.8\""))
        assertEquals("127.0.0.1", extractPrimaryIp("127.0.0.1"))
        assertEquals("127.0.0.1", extractPrimaryIp("127.0.0.1, 10.0.0.1"))
        assertNull(extractPrimaryIp(""))
        assertNull(extractPrimaryIp("unknown"))
        assertNull(extractPrimaryIp("not-an-ip, 999.1.1.1"))
        assertNull(extractPrimaryIp(null))
    }
}
