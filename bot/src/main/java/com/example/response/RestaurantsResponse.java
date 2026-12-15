package com.example.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record RestaurantsResponse(@JsonProperty("addresses") List<RestaurantResponse> restaurants) {
}
