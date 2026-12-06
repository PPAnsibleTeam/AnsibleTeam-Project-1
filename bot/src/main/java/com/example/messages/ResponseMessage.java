package com.example.messages;

import lombok.Getter;

@Getter
public enum ResponseMessage {
    NEW_MAIN_MESSAGE("Use the new Menu. Choose the option:"),
    MAIN_MESSAGE("Choose the option:"),
    MENU_MESSAGE("Choose the option:"),
    CLEAR_ORDER_MESSAGE("Order cleared. Choose the option:"),
    ORDER_EMPTY_MESSAGE("Order is clear. Choose the option:"),
    CHOOSE_PIZZA_MESSAGE("Current order:\n%s"),
    ADDED_PIZZA_MESSAGE("Added %s : %d.\nCurrent order:\n%s"),
    DELETED_PIZZA_MESSAGE("Deleted %s.\nCurrent order:\n%s"),
    QUANTITY_MESSAGE("Choose quantity or type number 1 to 20:"),
    RESTAURANT_NOT_CHOSE_MESSAGE("Choose the address"),
    BAD_QUANTITY_MESSAGE("Bad number. Choose quantity or type number 1 to 20, 0 to delete:"),
    PAYMENT_FAILED_MESSAGE("Cannot pay now. Try again later."),
    PAYMENT_SUCCESS_MESSAGE("There is the payment url: %s"),
    ORDER_MESSAGE("Your order:\n%s"),
    ORDER_CANCEL_MESSAGE("Order cancelled."),
    ORDER_CANCEL_FAILED_MESSAGE("Cannot cancel order. Try again later"),
    ACTIVEORDER("You have active order.\nYou can cancel it or pay with using the url:\n%s");

    private final String message;

    ResponseMessage(String message) {
        this.message = message;
    };
}
