package com.example.formatter;

import com.example.response.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class KeyboardFormatter {

    public InlineKeyboardMarkup createMainKeyboard() {
        InlineKeyboardButton catalog = InlineKeyboardButton.builder()
                .text("Menu")
                .callbackData("MENU")
                .build();

        InlineKeyboardButton order = InlineKeyboardButton.builder()
                .text("Order")
                .callbackData("ORDER")
                .build();

        InlineKeyboardButton restaurants = InlineKeyboardButton.builder()
                .text("Restaurants")
                .callbackData("RESTAURANTS")
                .build();

        InlineKeyboardRow row1 = new InlineKeyboardRow();
        row1.add(restaurants);
        row1.add(order);

        InlineKeyboardRow row2 = new InlineKeyboardRow();
        row2.add(catalog);

        return InlineKeyboardMarkup.builder().keyboard(List.of(row1, row2)).build();
    }

    public InlineKeyboardMarkup createMenuKeyboard(MenuResponse menu) {

        List<PositionResponse> position = menu.products();
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (int i = 0; i < position.size(); i += 2) {
            InlineKeyboardRow row = new InlineKeyboardRow();

            for (int j = i; j < Math.min(i + 2, position.size()); j++) {
                InlineKeyboardButton product = InlineKeyboardButton.builder()
                        .text("%s | %d ₽".formatted(position.get(j).name(), position.get(j).price()))
                        .callbackData("PRODUCT_%s_%d_%d".formatted(
                                position.get(j).name(),
                                position.get(j).id(),
                                position.get(j).price())
                        ).build();

                row.add(product);
            }

            rows.add(row);
        }

        InlineKeyboardRow row = new InlineKeyboardRow();

        InlineKeyboardButton exit = InlineKeyboardButton.builder()
                .text("Exit")
                .callbackData("MAIN-EXIT")
                .build();
        row.add(exit);
        rows.add(row);

        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    public InlineKeyboardMarkup createRestaurantsKeyboard(RestaurantsResponse list) {

        List<RestaurantResponse> position = list.restaurants();
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (int i = 0; i < position.size(); i += 2) {
            InlineKeyboardRow row = new InlineKeyboardRow();
            for (int j = i; j < Math.min(i + 2, position.size()); j++) {
                InlineKeyboardButton product = InlineKeyboardButton.builder()
                        .text(position.get(j).address())
                        .callbackData("ADDRESS_%s_%d".formatted(position.get(j).address(), position.get(j).id()))
                        .build();

                row.add(product);
            }

            rows.add(row);
        }

        InlineKeyboardRow row = new InlineKeyboardRow();

        InlineKeyboardButton exit = InlineKeyboardButton.builder()
                .text("Exit")
                .callbackData("MAIN-EXIT")
                .build();
        row.add(exit);
        rows.add(row);

        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    public InlineKeyboardMarkup createOrderKeyboard() {
        InlineKeyboardButton payment = InlineKeyboardButton.builder()
                .text("Pay")
                .callbackData("PAYMENT")
                .build();

        InlineKeyboardButton clear = InlineKeyboardButton.builder()
                .text("Clear/Cancel")
                .callbackData("CLEAR")
                .build();

        InlineKeyboardButton orders = InlineKeyboardButton.builder()
                .text("Orders")
                .callbackData("ORDERS")
                .build();

        InlineKeyboardButton exit = InlineKeyboardButton.builder()
                .text("Exit")
                .callbackData("MAIN-EXIT")
                .build();

        InlineKeyboardRow row1 = new InlineKeyboardRow();
        row1.add(payment);
        row1.add(orders);

        InlineKeyboardRow row2 = new InlineKeyboardRow();
        row2.add(clear);
        row2.add(exit);

        return InlineKeyboardMarkup.builder().keyboard(List.of(row1, row2)).build();
    }

    public InlineKeyboardMarkup createQuantityKeyboard() {
        InlineKeyboardButton one = InlineKeyboardButton.builder()
                .text("1")
                .callbackData("1")
                .build();

        InlineKeyboardButton two = InlineKeyboardButton.builder()
                .text("3")
                .callbackData("3")
                .build();

        InlineKeyboardButton three = InlineKeyboardButton.builder()
                .text("2")
                .callbackData("2")
                .build();

        InlineKeyboardButton four = InlineKeyboardButton.builder()
                .text("Remove")
                .callbackData("0")
                .build();

        InlineKeyboardButton exit = InlineKeyboardButton.builder()
                .text("Exit")
                .callbackData("MENU-EXIT")
                .build();

        InlineKeyboardRow row1 = new InlineKeyboardRow();
        row1.add(one);
        row1.add(three);

        InlineKeyboardRow row2 = new InlineKeyboardRow();
        row2.add(two);
        row2.add(four);

        InlineKeyboardRow row3 = new InlineKeyboardRow();
        row3.add(exit);

        return InlineKeyboardMarkup.builder().keyboard(List.of(row1, row2, row3)).build();
    }

    public String printCurrentOrder(Map<String, Integer> positions) {
        String order = "";
        int price = 0;
        for (Map.Entry<String, Integer> entry : positions.entrySet()) {
            price += entry.getValue() * Integer.parseInt(entry.getKey().split("_")[2]);
            order += entry.getKey().split("_")[0] + ": " + entry.getValue() + "\n";
        }
        if (order.isBlank()) {
            order = "Your order is empty\n";
        }
        order += "Price: %d".formatted(price);
        return order;
    }

    public String printOrders(OrdersResponse orders) {
        String order = "Your previous orders:\n";
        for (OrderResponse orderResponse : orders.orders()) {
            order += "Address: %s\nDate: %s\nPrice: %d\n".formatted(
                    orderResponse.address(),
                    orderResponse.createdAt(),
                    orderResponse.price()
            );
        }
        if (orders.orders().isEmpty()) {
            order = "Your orders is empty";
        }
        return order;
    }
}
