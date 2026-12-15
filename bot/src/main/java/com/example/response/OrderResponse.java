package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OrderResponse(@JsonProperty("created_at") String createdAt,
                            @JsonProperty("address") String address,
                            @JsonProperty("total") int price) {
}
