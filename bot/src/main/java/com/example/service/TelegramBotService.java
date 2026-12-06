
package com.example.service;

import com.example.mapper.OrderMapper;
import com.example.config.BotConfig;
import com.example.exception.NotQuantityMessageException;
import com.example.messages.ResponseMessage;
import com.example.request.OrderRequest;
import com.example.statehandler.ChatState;
import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
@RequiredArgsConstructor
@Slf4j
public class TelegramBotService implements SpringLongPollingBot,
        LongPollingSingleThreadUpdateConsumer {

    private final BotConfig botConfig;
    private final DatabaseService databaseService;
    private final BotAnswerService botAnswerService;
    private final OrderMapper orderMapper;
    private final RedisSessionService redisSessionService;

    @Override
    public String getBotToken() {
        return botConfig.token();
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                Long chatId = update.getCallbackQuery().getMessage().getChatId();
                processUpdate(update, chatId);
            } else if (update.hasMessage()) {
                Long chatId = update.getMessage().getChatId();
                processUpdate(update, chatId);
            }
        } catch (TelegramApiException e) {
            log.error("Telegram API error", e);
        } catch (NotQuantityMessageException e) {
            log.info("User wrote bad message");
        } catch (Exception e) {
            log.error("Error processing update", e);
        }
    }

    private void processUpdate(Update update, Long chatId) throws TelegramApiException {

        SessionTracker session = redisSessionService.getSession(chatId);
        log.info("Received session from redis {}", session);

        if (session == null || session.getState() == null) {
            log.info("Session {} is empty", chatId);
            initializeSession(chatId, update);
            log.info("Session {} was initialized", chatId);
            return;
        }

        if (update.hasCallbackQuery()) {
            processCallback(update, chatId, session);
        } else if (update.getMessage().hasText()) {
            processMessage(update, chatId, session);
        }
        redisSessionService.saveSession(chatId, session);
    }

    private void initializeSession(Long chatId, Update update) throws TelegramApiException {
        SessionTracker session = new SessionTracker();

        Message message = botAnswerService.createAndGetNewMain(chatId);
        session.setMenuId(message.getMessageId());

        int messageId = update.hasCallbackQuery()
                ? update.getCallbackQuery().getMessage().getMessageId()
                : update.getMessage().getMessageId();

        redisSessionService.saveSession(chatId, session);

        botAnswerService.deleteMessage(chatId, messageId);
    }

    private void processCallback(Update update, Long chatId, SessionTracker session) {

        CallbackQuery callbackQuery = update.getCallbackQuery();
        String callbackData = callbackQuery.getData();

        log.info("User {} pressed {}", chatId, callbackData);

        int menuId = callbackQuery.getMessage().getMessageId();

        if (ChatState.ACTIVEORDER.equals(session.getState())) {
            if ("CLEAR".equals(callbackData)) {
                clearOrder(chatId, session.getMenuId(), session);
            }
            processActiveOrder(chatId, session.getMenuId(), session.getUrl());
            return;
        }

        switch (callbackData) {
            case "MENU" -> {
                botAnswerService.createMenu(chatId, menuId, session.getOrder());
                session.setState(ChatState.MENU);
            }

            case "ORDERS" -> botAnswerService.createOrders(chatId, menuId);

            case "MENU-EXIT" -> {
                session.getOrder().remove(session.getLastProduct());
                session.setLastProduct(null);
                session.setState(ChatState.MENU);

                botAnswerService.createMenu(chatId, menuId, session.getOrder());
            }

            case "MAIN-EXIT" -> botAnswerService.createMain(chatId, menuId);

            case "ORDER", "ORDER-EXIT" -> {
                botAnswerService.createOrder(chatId, menuId, session.getOrder());
                session.setState(ChatState.MENU);
            }

            case "RESTAURANTS" -> {
                botAnswerService.createRestaurantsList(
                        chatId,
                        menuId,
                        session.getAddress()
                );
                session.setState(ChatState.ADDRESS);
            }

            case "CLEAR" -> clearOrder(chatId, menuId, session);

            case "PAYMENT" -> processPayment(chatId, menuId, session);

            default -> processAdditionalCallback(callbackData, chatId, menuId, session);
        }
    }

    private void clearOrder(Long chatId, int menuId, SessionTracker session) {
        if (ChatState.ACTIVEORDER.equals(session.getState())) {
            log.info("User {} has active order. Trying to cancel.", chatId);
            databaseService.cancelOrder(chatId)
                    .thenRun(() -> {
                        session.getOrder().clear();
                        session.setState(ChatState.MENU);
                        botAnswerService.createCancelOrder(
                                chatId,
                                menuId,
                                false
                        );
                        redisSessionService.saveSession(chatId, session);
                        log.info("User {} canceled order.", chatId);
                    })
                    .exceptionally(error -> {
                        log.error("Deleting order {} failed", chatId, error);

                        botAnswerService.createCancelOrder(
                                chatId,
                                menuId,
                                true
                        );

                        return null;
                    });

            return;
        }

        if (session.getOrder().isEmpty()) {
            botAnswerService.createOrder(chatId, menuId, ResponseMessage.ORDER_EMPTY_MESSAGE.getMessage());
        } else {
            session.getOrder().clear();
            botAnswerService.createOrder(chatId, menuId, ResponseMessage.CLEAR_ORDER_MESSAGE.getMessage());
        }
    }

    private void processPayment(Long chatId, int menuId, SessionTracker session) {
        if (session.getAddress() == null) {
            botAnswerService.createRestaurantNotChose(chatId, menuId);
            return;
        }

        if (session.getOrder().isEmpty()) {
            botAnswerService.createOrder(chatId, menuId, ResponseMessage.ORDER_EMPTY_MESSAGE.getMessage());
            return;
        }

        OrderRequest orderRequest = orderMapper.toRequest(session);

        databaseService.sendOrder(orderRequest, chatId)
                .thenAccept(response -> {
                    log.info("Order success for user {}", chatId);

                    session.setState(ChatState.ACTIVEORDER);
                    session.setUrl(response.url());

                    log.info("State for user {} is ACTIVEORDER", chatId);

                    redisSessionService.saveSession(chatId, session);

                    botAnswerService.createPaymentMenu(
                            chatId,
                            menuId,
                            response.url(),
                            false
                    );
                })
                .exceptionally(error -> {
                    log.error("Failed to send order", error);

                    botAnswerService.createPaymentMenu(
                            chatId,
                            menuId,
                            "",
                            true
                    );

                    return null;
                });
    }

    private void processActiveOrder(Long chatId, int menuId, String url) {
        botAnswerService.createOrder(chatId, menuId, ResponseMessage.ACTIVEORDER.getMessage().formatted(url));
    }

    private void processReport(Long chatId, int menuId) {
        botAnswerService.createReport(chatId, menuId);
    }

    private void processAdditionalCallback(
            String callbackData,
            Long chatId,
            int menuId,
            SessionTracker session
    ) {

        if (ChatState.QUANTITY.equals(session.getState())) {
            int quantity = Integer.parseInt(callbackData);
            updateQuantity(chatId, menuId, quantity, session);

        } else if (callbackData.startsWith("ADDRESS_")) {
            String address = callbackData.substring("ADDRESS_".length());

            session.setAddress(address);
            botAnswerService.createRestaurantsList(
                    chatId,
                    menuId,
                    session.getAddress()
            );


        } else if (callbackData.startsWith("PRODUCT_")) {
            String productName = callbackData.substring("PRODUCT_".length());

            log.info("User {} choose {}", chatId, productName);

            session.getOrder().put(productName, 0);
            session.setLastProduct(productName);
            session.setState(ChatState.QUANTITY);

            botAnswerService.createQuantityMenu(chatId, menuId);
        }
    }

    private void updateQuantity(
            Long chatId,
            int menuId,
            int quantity,
            SessionTracker session
    ) {
        String product = session.getLastProduct();

        if (quantity == 0) {
            session.getOrder().remove(product);

            botAnswerService.createDeletedPizzaMenu(
                    chatId,
                    menuId,
                    session
            );
        } else {
            session.getOrder().put(product, quantity);

            botAnswerService.createAddedPizzaMenu(
                    chatId,
                    menuId,
                    quantity,
                    session
            );
        }

        log.info(
                "User {} choose {} with quantity {}",
                chatId,
                product,
                quantity
        );

        log.info("User {} current order {}", chatId, session.getOrder());

        session.setState(ChatState.MENU);
    }

    private void processMessage(Update update, Long chatId, SessionTracker session)
            throws TelegramApiException, NotQuantityMessageException {

        String text = update.getMessage().getText();

        log.info("User {} writes {}", chatId, text);

        if (!ChatState.QUANTITY.equals(session.getState())) {

            if (text.equals("/report")) {
                log.info("User {} trying to get report", chatId);
                botAnswerService.createReport(chatId, session.getMenuId());
            }

            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );

            throw new NotQuantityMessageException();
        }

        int menuId = session.getMenuId();

        try {
            int quantity = Integer.parseInt(text);

            if (quantity < 0 || quantity > 20) {
                throw new NumberFormatException();
            }

            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );

            updateQuantity(chatId, menuId, quantity, session);

        } catch (NumberFormatException exception) {
            botAnswerService.createBadQuantityMenu(chatId, menuId);

            botAnswerService.deleteMessage(
                    chatId,
                    update.getMessage().getMessageId()
            );
        }
    }
}
