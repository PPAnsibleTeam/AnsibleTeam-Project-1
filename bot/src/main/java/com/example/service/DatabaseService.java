
package com.example.service;

import com.example.exception.AccessDeniedException;
import com.example.exception.DeletingOrderException;
import com.example.request.OrderRequest;
import com.example.response.*;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseService {

    private final WebClient client;
    private final Cache<String, CompletableFuture<MenuResponse>> cacheMenu;
    private final Cache<String, CompletableFuture<RestaurantsResponse>> cacheRestaurant;

    private static final String CACHE_MENU = "MENU";
    private static final String CACHE_ADDRESS = "ADDRESS";

    public CompletableFuture<MenuResponse> getCompletableFeatureMenu() {
        return getCachedData(
                cacheMenu,
                CACHE_MENU,
                "/menu",
                MenuResponse.class,
                "Getting menu from Go-Service"
        );
    }

    public CompletableFuture<RestaurantsResponse> getCompletableFeatureRestaurants() {
        return getCachedData(
                cacheRestaurant,
                CACHE_ADDRESS,
                "/addresses",
                RestaurantsResponse.class,
                "Getting addresses from Go-Service"
        );
    }

    private <T> CompletableFuture<T> getCachedData(
            Cache<String, CompletableFuture<T>> cache,
            String cacheKey,
            String uri,
            Class<T> responseType,
            String logMessage
    ) {
        return cache.get(cacheKey, key -> {
            CompletableFuture<T> future = client.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(responseType)
                    .toFuture();

            future.whenComplete((response, error) -> {
                if (error != null) {
                    log.error("{}", logMessage, error);
                    cache.asMap().remove(key, future);
                } else {
                    log.info("{}", logMessage);
                }
            });

            return future;
        });
    }

    public CompletableFuture<Void> cancelOrder(Long chatId) {
        return client.delete()
                .uri("/orders?telegram_id={id}", chatId)
                .retrieve()
                .onStatus(
                        status -> status.value() == 400,
                        response -> response.createException()
                                .map(error -> new DeletingOrderException(
                                        "Order not found for chat id " + chatId
                                ))
                )
                .bodyToMono(Void.class)
                .toFuture();
    }

    public CompletableFuture<PaymentResponse> sendOrder(
            OrderRequest orderRequest,
            Long chatId
    ) {
        log.info("chat_id={} order={}", chatId, orderRequest);

        return client.post()
                .uri("/orders?telegram_id={id}", chatId)
                .bodyValue(orderRequest)
                .retrieve()
                .bodyToMono(PaymentResponse.class)
                .toFuture();
    }

    public CompletableFuture<OrdersResponse> getCompletableFeatureOrders(Long chatId) {
        log.info("User {} getting orders", chatId);

        return client.get()
                .uri("/orders?telegram_id={id}", chatId)
                .retrieve()
                .bodyToMono(OrdersResponse.class)
                .doOnError(error -> log.warn("Cannot get orders", error))
                .toFuture();
    }

    public CompletableFuture<ReportResponse> getCompletableFutureReport(Long chatId) {
        log.info("User {} getting report", chatId);

        return client.get()
                .uri("/report?telegram_id={id}", chatId)
                .retrieve()
                .onStatus(
                    status -> status.value() == 403,
                    response -> Mono.error(new AccessDeniedException(chatId, "report"))
                )
                .bodyToMono(ReportResponse.class)
                .toFuture();
    }
}
