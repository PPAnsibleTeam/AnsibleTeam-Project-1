package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PaymentResponse(@JsonProperty("payment_url") String url) {
}
