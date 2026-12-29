package com.eventbooking.ticketing.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.EdECPrivateKeySpec;
import java.security.spec.NamedParameterSpec;
import java.util.Base64;

/**
 * 票码签名器：Ed25519 签名，产出 EB1.<base64url(payload)>.<base64url(signature)>。
 */
@Slf4j
@Component
public class TicketSigner {

    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DEV_DERIVE_LABEL = ":event-booking-ticket-sign";

    private final String kid;
    private final PrivateKey privateKey;

    public TicketSigner(
            @Value("${event-booking.ticketing.ticket-sign.kid:eb1}") String kid,
            @Value("${event-booking.ticketing.ticket-sign.private-key:}") String configuredPrivateKey,
            @Value("${security.jwt.secret:}") String jwtSecret) {
        this.kid = kid;
        byte[] seed = resolveSeed(configuredPrivateKey, jwtSecret);
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("Ed25519");
            this.privateKey = keyFactory.generatePrivate(new EdECPrivateKeySpec(NamedParameterSpec.ED25519, seed));
        } catch (Exception e) {
            throw new IllegalStateException("初始化票码 Ed25519 签名密钥失败", e);
        }
    }

    @PostConstruct
    public void logKeySource() {
        log.info("票码签名器初始化完成 kid={}", kid);
    }

    private byte[] resolveSeed(String configuredPrivateKey, String jwtSecret) {
        if (configuredPrivateKey != null && !configuredPrivateKey.isBlank()) {
            byte[] decoded = Base64.getDecoder().decode(configuredPrivateKey.trim());
            if (decoded.length == 32) {
                return decoded;
            }
            if (decoded.length >= 48) {
                return java.util.Arrays.copyOf(decoded, 32);
            }
            throw new IllegalStateException("票码签名私钥长度非法，需要 32 字节种子的 Base64");
        }
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("未配置票码签名私钥且缺少 JWT_SECRET，无法派生开发密钥");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] derived = digest.digest((jwtSecret + DEV_DERIVE_LABEL).getBytes(StandardCharsets.UTF_8));
            log.warn("未配置 event-booking.ticketing.ticket-sign.private-key，已从 JWT_SECRET 派生开发签名密钥，生产环境必须显式配置独立私钥");
            return derived;
        } catch (Exception e) {
            throw new IllegalStateException("派生票码签名密钥失败", e);
        }
    }

    /**
     * 生成签名票码。iat/exp 为 UTC 秒。
     */
    public String signTicketCode(Long ticketId, String ticketNo, Long eventId, long issuedAtEpochSecond,
                                 long expireAtEpochSecond) {
        String payload = "{\"ev\":\"" + eventId + "\",\"exp\":" + expireAtEpochSecond
                + ",\"iat\":" + issuedAtEpochSecond + ",\"kid\":\"" + kid + "\",\"tid\":\"" + ticketId
                + "\",\"tn\":\"" + ticketNo + "\",\"v\":1}";
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
        try {
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(privateKey);
            signer.update(payloadBytes);
            byte[] signature = signer.sign();
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return "EB1." + encoder.encodeToString(payloadBytes) + "." + encoder.encodeToString(signature);
        } catch (Exception e) {
            throw new IllegalStateException("生成票码签名失败", e);
        }
    }

    /**
     * 生成确定性的可读短票号，同一订单项同一序号重复生成结果一致。
     */
    public String buildTicketNo(String orderNo, Long orderItemId, int seq, String datePart) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((orderNo + ":" + orderItemId + ":" + seq).getBytes(StandardCharsets.UTF_8));
            StringBuilder suffix = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                suffix.append(ALPHABET.charAt((hash[i] & 0xFF) % ALPHABET.length()));
            }
            return "EB" + datePart + "-" + suffix;
        } catch (Exception e) {
            throw new IllegalStateException("生成票号失败", e);
        }
    }
}
