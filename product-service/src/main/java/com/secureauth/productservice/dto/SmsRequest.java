package com.secureauth.productservice.dto;

import lombok.Data;

@Data
public class SmsRequest {
    private String to;
    private String message;
}
