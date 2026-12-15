package com.example.statehandler;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@NoArgsConstructor
@Data
public class SessionTracker {
    private Map<String, Integer> order = new HashMap<>();
    private ChatState state = ChatState.MENU;
    private String lastProduct;
    private int menuId;
    private String address;
    private String url;
}
