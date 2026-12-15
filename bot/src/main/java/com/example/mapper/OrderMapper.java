package com.example.mapper;

import com.example.request.OrderRequest;
import com.example.request.PositionRequest;
import com.example.response.MenuResponse;
import com.example.statehandler.SessionTracker;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class OrderMapper {

    public OrderRequest toRequest(SessionTracker session) {
        Map<String, Integer> order = session.getOrder();
        List<PositionRequest> positionRequests = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : order.entrySet()) {
            positionRequests.add(new PositionRequest(Integer.parseInt(entry.getKey().split("_")[1]), entry.getValue()));
        }
        return new OrderRequest(Integer.parseInt(session.getAddress().split("_")[1]), positionRequests);
    }
}
