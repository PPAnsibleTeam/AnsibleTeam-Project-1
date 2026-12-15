package com.example.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record OrderRequest(@JsonProperty("address_id") int restaurantId,
                           @JsonProperty("positions") List<PositionRequest> positions) {

}
