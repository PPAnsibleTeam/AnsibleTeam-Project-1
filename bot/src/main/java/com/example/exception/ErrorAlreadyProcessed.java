package com.example.exception;

public class ErrorAlreadyProcessed extends RuntimeException {
    public ErrorAlreadyProcessed() {
        super("Error already processed");
    }
}
