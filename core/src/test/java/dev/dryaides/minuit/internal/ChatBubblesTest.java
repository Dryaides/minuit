package dev.dryaides.minuit.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatBubblesTest {

    /** The vanilla chat box line of Steve saying hello, with a colour code a server added, and an echoed command. */
    @Test
    void playerLineGivesItsWordsAndACommandOrFarSenderGivesNone() {
        ChatBubbles.Request said = ChatBubbles.request("Steve", "<Steve> §ehello there", 5);
        assertEquals("hello there", said.text());
        assertEquals("Steve", ChatBubbles.senderOf("<Steve> hello there"));
        assertNull(ChatBubbles.request("Steve", "<Steve> /tp Alex", 5));
        assertNull(ChatBubbles.request("Steve", "<Steve> hello", 40));
        assertNull(ChatBubbles.senderOf("Steve joined the game"));
    }

    /** A pasted paragraph: cut to three bubble lines with an ellipsis, shown for the ten-second ceiling. */
    @Test
    void longLineIsCut() {
        String words = "the quick brown fox jumps over the lazy dog ".repeat(6);
        ChatBubbles.Request said = ChatBubbles.request("Alex", "Alex: " + words, 0);
        assertTrue(said.text().length() <= 90 && said.text().endsWith("..."), said.text());
        assertEquals(200, said.lifeTicks());
    }
}
