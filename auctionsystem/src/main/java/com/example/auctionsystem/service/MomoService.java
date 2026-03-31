package com.example.auctionsystem.service;

import com.example.auctionsystem.config.MomoConfig;
import com.example.auctionsystem.dto.response.MomoPaymentResponse;
import com.example.auctionsystem.entity.User;
import com.example.auctionsystem.exception.ApiException;
import com.example.auctionsystem.utils.CryptoUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class MomoService {

    private static final Logger logger = LoggerFactory.getLogger(MomoService.class);
    private final MomoConfig momoConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public MomoService(MomoConfig momoConfig, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.momoConfig = momoConfig;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public MomoPaymentResponse createDepositRequest(String transactionId, BigDecimal amount, User user) {
        String orderId = transactionId;
        String requestId = transactionId;
        String requestType = "captureWallet";
        String orderInfo = "Auction Website - Nap tien cho: " + user.getFullName();

        Map<String, String> extraDataMap = new HashMap<>();
        extraDataMap.put("userEmail", user.getEmail());
        String extraData;
        try {
            extraData = Base64.getEncoder().encodeToString(objectMapper.writeValueAsString(extraDataMap).getBytes(StandardCharsets.UTF_8));
        } catch (JsonProcessingException e) {
            throw new ApiException("Lỗi tạo extraData cho Momo");
        }

        String rawSignature = "accessKey=" + momoConfig.getAccessKey() +
                "&amount=" + amount.longValue() +
                "&extraData=" + extraData +
                "&ipnUrl=" + momoConfig.getNotifyUrl() +
                "&orderId=" + orderId +
                "&orderInfo=" + orderInfo +
                "&partnerCode=" + momoConfig.getPartnerCode() +
                "&redirectUrl=" + momoConfig.getReturnUrl() +
                "&requestId=" + requestId +
                "&requestType=" + requestType;

        String signature = CryptoUtils.hmacSha256(rawSignature, momoConfig.getSecretKey());

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("partnerCode", momoConfig.getPartnerCode());
        requestBody.put("accessKey", momoConfig.getAccessKey());
        requestBody.put("requestId", requestId);
        requestBody.put("amount", amount);
        requestBody.put("orderId", orderId);
        requestBody.put("orderInfo", orderInfo);
        requestBody.put("redirectUrl", momoConfig.getReturnUrl());
        requestBody.put("ipnUrl", momoConfig.getNotifyUrl());
        requestBody.put("extraData", extraData);
        requestBody.put("requestType", requestType);
        requestBody.put("signature", signature);
        requestBody.put("lang", "vi");

        return restTemplate.postForObject(momoConfig.getEndpoint(), requestBody, MomoPaymentResponse.class);
    }
}