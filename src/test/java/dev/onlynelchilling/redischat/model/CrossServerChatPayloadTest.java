package dev.onlynelchilling.redischat.model;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CrossServerChatPayloadTest {

    @Test
    void encodesAndDecodesPayloadLosslessly() {
        CrossServerChatPayload original = new CrossServerChatPayload("server-1", "Alex", "&a[VIP] ", "Hello\0World");

        String encoded = original.encode();
        Optional<CrossServerChatPayload> decoded = CrossServerChatPayload.decode(encoded);

        assertTrue(decoded.isPresent());
        assertEquals(original, decoded.get());
    }

    @Test
    void returnsEmptyOptionalWhenPayloadIsMalformed() {
        assertTrue(CrossServerChatPayload.decode(null).isEmpty());
        assertTrue(CrossServerChatPayload.decode("").isEmpty());
        assertTrue(CrossServerChatPayload.decode("invalid_payload").isEmpty());
        assertTrue(CrossServerChatPayload.decode("only\0two").isEmpty());
    }
}
