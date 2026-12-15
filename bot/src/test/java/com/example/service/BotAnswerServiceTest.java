package com.example.service;

import com.example.formatter.KeyboardFormatter;
import com.example.statehandler.SessionTracker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BotAnswerServiceTest {

    @Mock
    private KeyboardFormatter formatter;
    @Mock
    private TelegramClient telegramClient;
    @Mock
    private DatabaseService databaseService;
    @Mock
    private RedisSessionService redisSessionService;

    @Test
    void confirmationSendsBillAndDeletesFinishedSession() {
        long chatId = 123456789L;
        int menuId = 41;
        String bill = "Order #15 is paid\nTotal: 1098 RUB";
        SessionTracker session = new SessionTracker();
        session.setMenuId(menuId);
        when(redisSessionService.getSession(chatId)).thenReturn(session);
        BotAnswerService service = new BotAnswerService(
                formatter,
                telegramClient,
                databaseService,
                redisSessionService
        );

        service.confirmOrder(chatId, bill);

        ArgumentCaptor<EditMessageText> messageCaptor = ArgumentCaptor.forClass(EditMessageText.class);
        await().atMost(2, SECONDS).untilAsserted(() -> {
            verify(telegramClient).execute(messageCaptor.capture());
            verify(redisSessionService).deleteSession(chatId);
        });
        assertThat(messageCaptor.getValue().getChatId()).isEqualTo(Long.toString(chatId));
        assertThat(messageCaptor.getValue().getMessageId()).isEqualTo(menuId);
        assertThat(messageCaptor.getValue().getText()).isEqualTo(bill);
    }
}
