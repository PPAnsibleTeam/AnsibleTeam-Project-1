package com.example.formatter;

import com.example.response.OrderResponse;
import com.example.response.OrdersResponse;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeyboardFormatterTest {

    private final KeyboardFormatter formatter = new KeyboardFormatter();

    @Test
    void printsEachCartPositionAndCalculatesTotal() {
        Map<String, Integer> cart = new LinkedHashMap<>();
        cart.put("Margherita_5_549", 2);
        cart.put("Pepperoni_8_649", 1);

        assertThat(formatter.printCurrentOrder(cart))
                .isEqualTo("Margherita: 2\nPepperoni: 1\nPrice: 1747");
    }

    @Test
    void printsExplicitMessageForEmptyCart() {
        assertThat(formatter.printCurrentOrder(Map.of()))
                .isEqualTo("Your order is empty\nPrice: 0");
    }

    @Test
    void printsAddressDateAndTotalForOrderHistory() {
        OrdersResponse history = new OrdersResponse(List.of(
                new OrderResponse("2026-12-09T10:15:00Z", "Nevsky prospect 1", 1747)
        ));

        assertThat(formatter.printOrders(history))
                .contains("Address: Nevsky prospect 1")
                .contains("Date: 2026-12-09T10:15:00Z")
                .contains("Price: 1747");
    }
}
