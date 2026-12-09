package dev.markdsouza.godmodecode.integrity;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Where a request came from.
 *
 * Every request reaches this application through Cloudflare's tunnel and then
 * Caddy, so the connection's own peer is always Caddy. Cloudflare's edge writes
 * the visitor's address into {@link #HEADER}, overwriting anything the visitor
 * sent, and the origin has no public address for a request to arrive by any
 * other route (ADR-0002) — which is what makes the header trustworthy here.
 * Absent, as it is locally, the peer address is the best there is.
 */
public final class ClientAddress {

    public static final String HEADER = "CF-Connecting-IP";

    private ClientAddress() {}

    public static String of(HttpServletRequest request) {
        String forwarded = request.getHeader(HEADER);
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.strip();
    }
}
