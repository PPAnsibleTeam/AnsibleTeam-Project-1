package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record MenuResponse (@JsonProperty("positions") List<PositionResponse> products) {
}
