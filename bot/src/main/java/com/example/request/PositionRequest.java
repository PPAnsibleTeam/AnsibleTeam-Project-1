package com.example.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PositionRequest(@JsonProperty("position_id") int id,
                              @JsonProperty("quantity") int quantity) {
}
