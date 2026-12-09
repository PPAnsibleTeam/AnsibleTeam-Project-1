package com.example.controller;

import com.example.exception.advice.GlobalExceptionHandler;
import com.example.service.BotAnswerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private BotAnswerService botAnswerService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new PaymentController(botAnswerService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void acceptsValidBillConfirmation() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"Order #15 is paid\"}"))
                .andExpect(status().isOk());

        verify(botAnswerService).confirmOrder(123456789L, "Order #15 is paid");
    }

    @Test
    void rejectsRequestWithoutTelegramId() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"Order #15 is paid\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsNonPositiveTelegramId() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"Order #15 is paid\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsNonNumericTelegramId() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "not-a-number")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"Order #15 is paid\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsMissingRequestBody() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsMalformedRequestBody() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsMissingBill() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void rejectsEmptyBill() throws Exception {
        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(botAnswerService);
    }

    @Test
    void returnsBadRequestWhenBillCannotBeDelivered() throws Exception {
        doThrow(new IllegalStateException("session not found"))
                .when(botAnswerService).confirmOrder(123456789L, "Order #15 is paid");

        mockMvc.perform(post("/v1/confirm")
                        .queryParam("telegram_id", "123456789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bill\":\"Order #15 is paid\"}"))
                .andExpect(status().isBadRequest());
    }
}
