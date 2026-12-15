package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record OrdersResponse(@JsonProperty("orders") List<OrderResponse> orders) {
}
