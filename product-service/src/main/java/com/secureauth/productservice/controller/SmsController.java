package com.secureauth.productservice.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.secureauth.productservice.service.SmsService;

@RestController
@RequestMapping("/api/sms")
public class SmsController {

    private final SmsService smsService;

    public SmsController(SmsService smsService) {
        this.smsService = smsService;
    }

    @PostMapping("/send")
    public ResponseEntity<?> sendSms(
            @RequestParam String to,
            @RequestParam String message
    ) {
        String sid = smsService.sendSms(to, message);
        return ResponseEntity.ok("SMS sent successfully. SID: " + sid);
    }
}