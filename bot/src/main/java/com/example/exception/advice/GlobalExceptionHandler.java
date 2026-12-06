package com.example.exception.advice;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<String> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        log.error("Missing request parameter");
        log.error("URI: {}", request.getRequestURI());
        log.error("Method: {}", request.getMethod());
        log.error("Query: {}", request.getQueryString());
        log.error("Parameters: {}", request.getParameterMap());
        log.error("Missing parameter: {}", ex.getParameterName());

        return ResponseEntity
                .badRequest()
                .body("Missing parameter: " + ex.getParameterName());
    }

    @ExceptionHandler(TelegramApiException.class)
    public void handleTelegramApiException(TelegramApiException ex) {
        log.error("Telegram API error: {}", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public void handleException(Exception ex) {
        log.error("Exception: {}", ex.getMessage());
    }
}