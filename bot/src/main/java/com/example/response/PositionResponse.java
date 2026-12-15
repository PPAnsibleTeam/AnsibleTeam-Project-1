package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PositionResponse(@JsonProperty("id") int id,
                               @JsonProperty("name") String name,
                               @JsonProperty("price") int price) {
}
