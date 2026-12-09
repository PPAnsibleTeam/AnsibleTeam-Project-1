package com.example.service;

import com.example.config.BotConfig;
import com.example.mapper.OrderMapper;
import com.example.messages.ResponseMessage;
import com.example.request.OrderRequest;
import com.example.request.PositionRequest;
import com.example.response.PaymentResponse;
import com.example.statehandler.ChatState;
import com.example.statehandler.SessionTracker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.util.concurrent.CompletableFuture;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramBotServiceTest {

    private static final long CHAT_ID = 123456789L;
    private static final int MENU_ID = 41;
    private static final int USER_MESSAGE_ID = 73;
    private static final String PRODUCT = "Margherita_5_549";

    @Mock
    private DatabaseService databaseService;
    @Mock
    private BotAnswerService botAnswerService;
    @Mock
    private OrderMapper orderMapper;
    @Mock
    private RedisSessionService redisSessionService;

    private TelegramBotService service;

    @BeforeEach
    void setUp() {
        service = new TelegramBotService(
                new BotConfig("test-token"),
                databaseService,
                botAnswerService,
                orderMapper,
                redisSessionService
        );
    }

    @Test
    void initializesSessionAndShowsMainMenuForFirstMessage() throws Exception {
        Update update = firstMessageUpdate();
        Message mainMenu = org.mockito.Mockito.mock(Message.class);
        when(mainMenu.getMessageId()).thenReturn(MENU_ID);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(null);
        when(botAnswerService.createAndGetNewMain(CHAT_ID)).thenReturn(mainMenu);

        service.consume(update);

        var sessionCaptor = org.mockito.ArgumentCaptor.forClass(SessionTracker.class);
        verify(redisSessionService).saveSession(org.mockito.ArgumentMatchers.eq(CHAT_ID), sessionCaptor.capture());
        assertThat(sessionCaptor.getValue().getState()).isEqualTo(ChatState.MENU);
        assertThat(sessionCaptor.getValue().getMenuId()).isEqualTo(MENU_ID);
        verify(botAnswerService).deleteMessage(CHAT_ID, USER_MESSAGE_ID);
    }

    @Test
    void zeroQuantityRemovesPositionFromCart() throws Exception {
        SessionTracker session = quantitySession(2);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(textUpdate("0"));

        assertThat(session.getOrder()).doesNotContainKey(PRODUCT);
        assertThat(session.getState()).isEqualTo(ChatState.MENU);
        verify(botAnswerService).createDeletedPizzaMenu(CHAT_ID, MENU_ID, session);
    }

    @Test
    void validQuantityAddsPositionToCart() throws Exception {
        SessionTracker session = quantitySession(0);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(textUpdate("20"));

        assertThat(session.getOrder()).containsEntry(PRODUCT, 20);
        assertThat(session.getState()).isEqualTo(ChatState.MENU);
        verify(botAnswerService).createAddedPizzaMenu(CHAT_ID, MENU_ID, 20, session);
    }

    @Test
    void negativeQuantityIsRejectedWithoutChangingCart() throws Exception {
        assertInvalidQuantityDoesNotChangeCart("-1");
    }

    @Test
    void quantityAboveTwentyIsRejectedWithoutChangingCart() throws Exception {
        assertInvalidQuantityDoesNotChangeCart("21");
    }

    @Test
    void nonNumericQuantityIsRejectedWithoutChangingCart() throws Exception {
        assertInvalidQuantityDoesNotChangeCart("two");
    }

    @Test
    void paymentIsRejectedWhenCartIsEmpty() {
        SessionTracker session = menuSession();
        session.setAddress("Nevsky prospect 1_17");
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(callbackUpdate("PAYMENT"));

        verify(botAnswerService).createOrder(CHAT_ID, MENU_ID, ResponseMessage.ORDER_EMPTY_MESSAGE.getMessage());
        verify(databaseService, never()).sendOrder(any(), any());
    }

    @Test
    void paymentIsRejectedWhenRestaurantIsNotSelected() {
        SessionTracker session = menuSession();
        session.getOrder().put(PRODUCT, 1);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(callbackUpdate("PAYMENT"));

        verify(botAnswerService).createRestaurantNotChose(CHAT_ID, MENU_ID);
        verify(databaseService, never()).sendOrder(any(), any());
    }

    @Test
    void successfulPaymentRequestActivatesOrderAndShowsPaymentLink() {
        SessionTracker session = menuSession();
        session.setAddress("Nevsky prospect 1_17");
        session.getOrder().put(PRODUCT, 2);
        OrderRequest request = new OrderRequest(17, List.of(new PositionRequest(5, 2)));
        String paymentUrl = "https://pay.example/orders/15";
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);
        when(orderMapper.toRequest(session)).thenReturn(request);
        when(databaseService.sendOrder(request, CHAT_ID))
                .thenReturn(CompletableFuture.completedFuture(new PaymentResponse(paymentUrl)));

        service.consume(callbackUpdate("PAYMENT"));

        assertThat(session.getState()).isEqualTo(ChatState.ACTIVEORDER);
        assertThat(session.getUrl()).isEqualTo(paymentUrl);
        verify(botAnswerService).createPaymentMenu(CHAT_ID, MENU_ID, paymentUrl, false);
    }

    @Test
    void selectedProductRequestsQuantityWithoutAddingPositiveAmount() {
        SessionTracker session = menuSession();
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(callbackUpdate("PRODUCT_" + PRODUCT));

        assertThat(session.getOrder()).containsEntry(PRODUCT, 0);
        assertThat(session.getLastProduct()).isEqualTo(PRODUCT);
        assertThat(session.getState()).isEqualTo(ChatState.QUANTITY);
        verify(botAnswerService).createQuantityMenu(CHAT_ID, MENU_ID);
    }

    @Test
    void activeOrderCannotBeModified() {
        SessionTracker session = menuSession();
        session.setState(ChatState.ACTIVEORDER);
        session.setUrl("https://pay.example/orders/15");
        session.getOrder().put(PRODUCT, 2);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(callbackUpdate("PRODUCT_Pepperoni_8_649"));

        assertThat(session.getOrder()).containsOnlyKeys(PRODUCT);
        verify(botAnswerService).createOrder(
                CHAT_ID,
                MENU_ID,
                ResponseMessage.ACTIVEORDER.getMessage().formatted(session.getUrl())
        );
        verify(botAnswerService, never()).createQuantityMenu(anyLong(), anyInt());
    }

    @Test
    void activeOrderCanBeCancelled() {
        SessionTracker session = menuSession();
        session.setState(ChatState.ACTIVEORDER);
        session.getOrder().put(PRODUCT, 2);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);
        when(databaseService.cancelOrder(CHAT_ID)).thenReturn(CompletableFuture.completedFuture(null));

        service.consume(callbackUpdate("CLEAR"));

        assertThat(session.getOrder()).isEmpty();
        assertThat(session.getState()).isEqualTo(ChatState.MENU);
        verify(databaseService).cancelOrder(CHAT_ID);
        verify(botAnswerService).createCancelOrder(CHAT_ID, MENU_ID, false);
    }

    private void assertInvalidQuantityDoesNotChangeCart(String value) throws Exception {
        SessionTracker session = quantitySession(2);
        when(redisSessionService.getSession(CHAT_ID)).thenReturn(session);

        service.consume(textUpdate(value));

        assertThat(session.getOrder()).containsEntry(PRODUCT, 2);
        assertThat(session.getState()).isEqualTo(ChatState.QUANTITY);
        verify(botAnswerService).createBadQuantityMenu(CHAT_ID, MENU_ID);
        verify(botAnswerService, never()).createAddedPizzaMenu(anyLong(), anyInt(), anyInt(), any());
        verify(botAnswerService, never()).createDeletedPizzaMenu(anyLong(), anyInt(), any());
    }

    private SessionTracker menuSession() {
        SessionTracker session = new SessionTracker();
        session.setMenuId(MENU_ID);
        return session;
    }

    private SessionTracker quantitySession(int quantity) {
        SessionTracker session = menuSession();
        session.setState(ChatState.QUANTITY);
        session.setLastProduct(PRODUCT);
        session.getOrder().put(PRODUCT, quantity);
        return session;
    }

    private Update textUpdate(String text) {
        Update update = firstMessageUpdate();
        Message message = update.getMessage();
        when(message.hasText()).thenReturn(true);
        when(message.getText()).thenReturn(text);
        return update;
    }

    private Update firstMessageUpdate() {
        Update update = org.mockito.Mockito.mock(Update.class);
        Message message = org.mockito.Mockito.mock(Message.class);
        when(update.hasCallbackQuery()).thenReturn(false);
        when(update.hasMessage()).thenReturn(true);
        when(update.getMessage()).thenReturn(message);
        when(message.getChatId()).thenReturn(CHAT_ID);
        when(message.getMessageId()).thenReturn(USER_MESSAGE_ID);
        return update;
    }

    private Update callbackUpdate(String data) {
        Update update = org.mockito.Mockito.mock(Update.class);
        CallbackQuery callback = org.mockito.Mockito.mock(CallbackQuery.class);
        Message message = org.mockito.Mockito.mock(Message.class);
        when(update.hasCallbackQuery()).thenReturn(true);
        when(update.getCallbackQuery()).thenReturn(callback);
        when(callback.getMessage()).thenReturn(message);
        when(callback.getData()).thenReturn(data);
        when(message.getChatId()).thenReturn(CHAT_ID);
        when(message.getMessageId()).thenReturn(MENU_ID);
        return update;
    }
}
