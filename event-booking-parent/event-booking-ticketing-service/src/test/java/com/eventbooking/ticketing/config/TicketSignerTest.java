package com.eventbooking.ticketing.config;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketSignerTest {

    @Test
    void should_generate_eb1_code_with_payload_and_deterministic_signature() {
        TicketSigner signer = new TicketSigner("eb1", "", "unit-test-jwt-secret-0123456789abcdef");
        String first = signer.signTicketCode(1001L, "EB20261225-ABCDEFGH", 99L, 1767225600L, 1767312000L);
        String second = signer.signTicketCode(1001L, "EB20261225-ABCDEFGH", 99L, 1767225600L, 1767312000L);
        assertEquals(first, second, "Ed25519 签名确定性：相同输入重复签名结果一致");
        String[] segments = first.split("\\.");
        assertEquals(3, segments.length);
        assertEquals("EB1", segments[0]);
        String payload = new String(Base64.getUrlDecoder().decode(segments[1]), StandardCharsets.UTF_8);
        assertTrue(payload.contains("\"tid\":\"1001\""));
        assertTrue(payload.contains("\"tn\":\"EB20261225-ABCDEFGH\""));
        assertTrue(payload.contains("\"ev\":\"99\""));
        assertTrue(payload.contains("\"v\":1"));
        assertTrue(Base64.getUrlDecoder().decode(segments[2]).length == 64);
    }

    @Test
    void should_build_stable_unique_ticket_no() {
        TicketSigner signer = new TicketSigner("eb1", "", "unit-test-jwt-secret-0123456789abcdef");
        String no1 = signer.buildTicketNo("ORD1", 10L, 1, "20261225");
        String no1Again = signer.buildTicketNo("ORD1", 10L, 1, "20261225");
        String no2 = signer.buildTicketNo("ORD1", 10L, 2, "20261225");
        assertEquals(no1, no1Again);
        assertNotEquals(no1, no2);
        assertTrue(no1.startsWith("EB20261225-"));
        assertEquals(19, no1.length());
    }
}
