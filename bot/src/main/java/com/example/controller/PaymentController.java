package com.example.controller;

import com.example.response.ConfirmResponse;
import com.example.service.BotAnswerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final BotAnswerService botAnswerService;

    @PostMapping("/confirm")
    public ResponseEntity<Void> confirmOrder(
            @RequestParam("telegram_id") @Positive Long telegramId,
            @Valid @RequestBody ConfirmResponse response,
            HttpServletRequest request
    ) {
        log.info("Request {} with body {} received", request.getRequestURI(), response);
        try {
            botAnswerService.confirmOrder(telegramId, response.bill());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
