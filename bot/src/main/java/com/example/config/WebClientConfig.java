package com.example.config;

import com.example.response.MenuResponse;
import com.example.response.RestaurantsResponse;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.concurrent.CompletableFuture;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient(@Value("${service.go.url}") String goUrl) {
        return WebClient.builder().baseUrl(goUrl).build();
    }

    @Bean
    public Cache<String, CompletableFuture<MenuResponse>> menuCache() {
        return Caffeine.newBuilder().build();
    }

    @Bean
    public Cache<String, CompletableFuture<RestaurantsResponse>> addressesCache() {
        return Caffeine.newBuilder().build();
    }
}
