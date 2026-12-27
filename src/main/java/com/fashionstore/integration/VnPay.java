package com.fashionstore.integration;

import com.fashionstore.model.Payment;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Chỉ hỗ trợ môi trường thử nghiệm VNPay 2.1.0. */
public final class VnPay {
    private static final String URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss", Locale.ROOT)
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    private final String terminal, secret, returnUrl;

    public VnPay(Map<String,String> env) {
        terminal = env.getOrDefault("VNP_TMN_CODE", "");
        secret = env.getOrDefault("VNP_HASH_SECRET", "");
        returnUrl = env.getOrDefault("VNP_RETURN_URL", "");
    }

    public boolean enabled() {
        return terminal.matches("[A-Za-z0-9]{8}") && !secret.isBlank()
                && returnUrl.matches("https://[^?#\\s]+/payment/vnpay/return");
    }

    private String query(Map<String,String> params) {
        return new TreeMap<>(params).entrySet().stream()
            .filter(e -> !e.getValue().isEmpty())
            .map(e -> e.getKey()+"="+URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
            .collect(Collectors.joining("&"));
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    public String url(Payment payment, String ip) {
        if (!enabled()) throw new IllegalStateException("VNPay sandbox disabled");
        Instant created = payment.createdAt().toInstant();
        Map<String,String> p = new TreeMap<>();
        p.put("vnp_Version","2.1.0");
        p.put("vnp_Command","pay");
        p.put("vnp_TmnCode",terminal);
        p.put("vnp_Amount",payment.amount().movePointRight(2).toBigIntegerExact().toString());
        p.put("vnp_CurrCode","VND");
        p.put("vnp_TxnRef",payment.transactionReference());
        p.put("vnp_OrderInfo","Thanh toan don " + payment.transactionReference());
        p.put("vnp_OrderType","other");
        p.put("vnp_Locale","vn");
        p.put("vnp_ReturnUrl",returnUrl);
        p.put("vnp_IpAddr",ip);
        p.put("vnp_CreateDate",TIME.format(created));
        p.put("vnp_ExpireDate",TIME.format(created.plusSeconds(900)));
        String data = query(p);
        return URL + data + "&vnp_SecureHash=" + HexFormat.of().formatHex(sign(data));
    }

    public boolean valid(Map<String,String> params) {
        if (!enabled() || !terminal.equals(params.get("vnp_TmnCode"))) return false;
        var fields = new TreeMap<>(params);
        String signature = fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");
        return signature != null && signature.matches("[a-fA-F0-9]{128}")
                && MessageDigest.isEqual(sign(query(fields)), HexFormat.of().parseHex(signature));
    }
}
