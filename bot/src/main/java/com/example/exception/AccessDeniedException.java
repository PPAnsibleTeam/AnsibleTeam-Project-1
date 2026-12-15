package com.example.exception;

public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(Long chatId, String action) {
        super("User %d doesnt have right to get %s".formatted(chatId, action));
    }
}
