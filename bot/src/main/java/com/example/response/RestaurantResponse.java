package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RestaurantResponse(@JsonProperty("id") int id,
                                 @JsonProperty("address") String address) {
}
