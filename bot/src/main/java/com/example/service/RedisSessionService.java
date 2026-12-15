package com.example.service;

import com.example.statehandler.SessionTracker;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.json.JsonParseException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RedisSessionService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String SESSION_PREFIX = "telegram:session:";

    public SessionTracker getSession(Long chatId) {
        String json = redisTemplate.opsForValue()
                .get(SESSION_PREFIX + chatId);

        if (json == null) {
            return null;
        }

        try {
            return objectMapper.readValue(json, SessionTracker.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Cannot deserialize session", e);
        }
    }

    public void saveSession(Long chatId, SessionTracker session) {
        try {
            String json = objectMapper.writeValueAsString(session);

            redisTemplate.opsForValue().set(
                    SESSION_PREFIX + chatId,
                    json,
                    Duration.ofHours(24)
            );
        } catch (JacksonException e) {
            throw new IllegalStateException("Cannot serialize session", e);
        }
    }

    public void deleteSession(Long chatId) {
        redisTemplate.delete(SESSION_PREFIX + chatId);
    }
}
