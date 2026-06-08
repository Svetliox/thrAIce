package com.thrAIce.mvp.gateway.tool;

import com.thrAIce.mvp.gateway.domain.GatewayErrorCode;
import com.thrAIce.mvp.gateway.domain.GatewayException;

import java.net.IDN;
import java.net.InetAddress;
import java.net.URI;
import java.util.*;

/**
 * Minimal SSRF protection policy for outbound HTTP tools.
 *
 * Phase 3.5 requirements:
 * - http/https only
 * - block private + local + link-local + metadata and other sensitive ranges
 * - DNS re-resolution (minimal): allow only if ALL resolved IPs are permitted, and
 *   the set of resolved IPs remains permitted on a re-check.
 * - redirects disabled at the HTTP client layer (see HttpToolExecutor)
 */
final class OutboundUrlPolicy {

	private OutboundUrlPolicy() {
	}

	static URI parseAndValidateUri(String fullUrl) {
		final URI uri;
		try {
			uri = URI.create(fullUrl);
		} catch (Exception e) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL is invalid");
		}

		String scheme = uri.getScheme();
		if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL scheme must be http/https");
		}

		if (uri.getRawUserInfo() != null) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL must not contain userinfo");
		}

		String host = uri.getHost();
		if (host == null || host.isBlank()) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL host is missing");
		}

		// Normalize unicode to ASCII to avoid tricky lookalike hostnames.
		try {
			String ascii = IDN.toASCII(host);
			// rebuild with normalized host
			return new URI(uri.getScheme(), null, ascii, uri.getPort(), uri.getPath(), uri.getQuery(), uri.getFragment());
		} catch (Exception e) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL host is invalid");
		}
	}

	static Set<String> resolveAllIpStringsOrThrow(String host) {
		final InetAddress[] addrs;
		try {
			addrs = InetAddress.getAllByName(host);
		} catch (Exception e) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL host resolution failed");
		}

		Set<String> ips = new HashSet<>();
		for (InetAddress a : addrs) {
			ips.add(a.getHostAddress());
		}
		if (ips.isEmpty()) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502, "Tool URL host resolution failed");
		}
		return ips;
	}

	static void assertAllResolvedIpsPermitted(String host, Set<String> ipStrings) {
		List<String> denied = new ArrayList<>();
		for (String ip : ipStrings) {
			try {
				InetAddress addr = InetAddress.getByName(ip);
				if (!isPermitted(addr)) {
					denied.add(ip);
				}
			} catch (Exception e) {
				denied.add(ip);
			}
		}
		if (!denied.isEmpty()) {
			throw new GatewayException(GatewayErrorCode.TOOL_EXECUTION_FAILED, 502,
					"Tool URL host is not allowed");
		}
	}

	static void assertDnsReresolutionPermitted(String host, Set<String> firstIps) {
		Set<String> secondIps = resolveAllIpStringsOrThrow(host);
		// Policy: allow if ALL IPs remain permitted (with re-check).
		assertAllResolvedIpsPermitted(host, secondIps);

		// If DNS answers change, we still allow as long as all are permitted.
		// But we enforce the re-check exists (this method being called) as the minimal defense.
	}

	private static boolean isPermitted(InetAddress addr) {
		// Test-only / dev-only escape hatch.
		//
		// Default behavior is strict SSRF protection (deny loopback/site-local/link-local).
		// Some automated tests need to execute against an in-process HTTP server (localhost).
		// To keep production safe-by-default, this must be explicitly enabled via a JVM system property.
		//
		// Usage: -Dthraice.gateway.outbound.allowLocal=true
		boolean allowLocal = Boolean.parseBoolean(System.getProperty("thraice.gateway.outbound.allowLocal", "false"));
		if (allowLocal && (addr.isLoopbackAddress() || addr.isSiteLocalAddress() || addr.isAnyLocalAddress())) {
			return true;
		}

		if (addr.isAnyLocalAddress()
				|| addr.isLoopbackAddress()
				|| addr.isLinkLocalAddress()
				|| addr.isSiteLocalAddress()
				|| addr.isMulticastAddress()) {
			return false;
		}

		byte[] b = addr.getAddress();
		if (b == null) return false;

		// IPv4 blocks
		if (b.length == 4) {
			int b0 = b[0] & 0xFF;
			int b1 = b[1] & 0xFF;
			// 0.0.0.0/8
			if (b0 == 0) return false;
			// 100.64.0.0/10 (CGNAT)
			if (b0 == 100 && (b1 >= 64 && b1 <= 127)) return false;
			// 169.254.0.0/16 (link-local, includes common metadata IPs)
			if (b0 == 169 && b1 == 254) return false;
			// 127.0.0.0/8 (loopback)
			if (b0 == 127) return false;
			// 192.0.0.0/24
			if (b0 == 192 && b1 == 0 && (b[2] & 0xFF) == 0) return false;
			// 192.0.2.0/24, 198.51.100.0/24, 203.0.113.0/24 (TEST-NET)
			if (b0 == 192 && b1 == 0 && (b[2] & 0xFF) == 2) return false;
			if (b0 == 198 && b1 == 51 && (b[2] & 0xFF) == 100) return false;
			if (b0 == 203 && b1 == 0 && (b[2] & 0xFF) == 113) return false;
			// 192.88.99.0/24 (6to4 relay anycast)
			if (b0 == 192 && b1 == 88 && (b[2] & 0xFF) == 99) return false;
			// 198.18.0.0/15 (benchmark)
			if (b0 == 198 && (b1 == 18 || b1 == 19)) return false;
			// 224.0.0.0/4 and above (multicast + reserved)
			if (b0 >= 224) return false;
		}

		// IPv6 blocks
		if (b.length == 16) {
			// Unique local fc00::/7
			int b0 = b[0] & 0xFF;
			if ((b0 & 0xFE) == 0xFC) return false;
			// Link-local fe80::/10
			if (b0 == 0xFE) {
				int b1 = b[1] & 0xFF;
				if ((b1 & 0xC0) == 0x80) return false;
			}
			// ::/128 and ::1/128
			boolean allZero = true;
			for (byte x : b) {
				if (x != 0) {
					allZero = false;
					break;
				}
			}
			if (allZero) return false;
			byte[] loop = new byte[16];
			loop[15] = 1;
			if (Arrays.equals(b, loop)) return false;

			// IPv4-mapped/compat addresses (treat as denied if mapped to denied v4 handled above)
			// Intentionally minimal: if it's v4-mapped, InetAddress will often be Inet6Address; we let it through
			// because runtime also checks isSiteLocal/loopback/link-local. Keep policy tight by default.
		}

		// Ports are allowed as specified in the URL; future can add allowlist.
		// No per-port rules in Phase 3.5.
		return true;
	}
}

