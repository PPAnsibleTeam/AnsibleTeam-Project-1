package com.example.response;

import jakarta.validation.constraints.NotEmpty;

public record ConfirmResponse(@NotEmpty String bill) {
}
