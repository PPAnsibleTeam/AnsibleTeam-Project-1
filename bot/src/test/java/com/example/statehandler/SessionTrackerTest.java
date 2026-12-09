package com.example.statehandler;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionTrackerTest {

    @Test
    void newSessionStartsWithEmptyCartAndMenuState() {
        SessionTracker session = new SessionTracker();

        assertThat(session.getOrder()).isEmpty();
        assertThat(session.getState()).isEqualTo(ChatState.MENU);
        assertThat(session.getLastProduct()).isNull();
        assertThat(session.getAddress()).isNull();
        assertThat(session.getUrl()).isNull();
    }
}
