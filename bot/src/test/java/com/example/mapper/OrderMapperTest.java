package com.example.mapper;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.example.request.OrderRequest;
import com.example.request.PositionRequest;
import com.example.statehandler.SessionTracker;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OrderMapperTest {

    private final OrderMapper mapper = new OrderMapper();

    @Test
    void mapsSelectedAddressAndCartToApiRequest() {
        SessionTracker session = new SessionTracker();
        session.setAddress("Nevsky prospect 1_17");
        session.setOrder(new LinkedHashMap<>(Map.of(
                "Margherita_5_549", 2,
                "Pepperoni_8_649", 1
        )));

        OrderRequest request = mapper.toRequest(session);

        assertThat(request.restaurantId()).isEqualTo(17);
        assertThat(request.positions()).containsExactlyInAnyOrder(
                new PositionRequest(5, 2),
                new PositionRequest(8, 1)
        );
    }

    @Test
    void declaresApiContractJsonFieldNames() {
        assertThat(OrderRequest.class.getRecordComponents())
                .extracting(component -> component.getAccessor().getAnnotation(JsonProperty.class).value())
                .containsExactly("address_id", "positions");
        assertThat(PositionRequest.class.getRecordComponents())
                .extracting(component -> component.getAccessor().getAnnotation(JsonProperty.class).value())
                .containsExactly("position_id", "quantity");
    }
}
