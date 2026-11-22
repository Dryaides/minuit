package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Bubble;
import dev.dryaides.minuit.BubbleStyle;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.client.WorldBubbles;

/**
 * A player's chat line as a speech bubble over that player, when the player switched
 * {@link MinuitClient#chatBubbles()} on. Each family's hook finds the sender's entity after the game's
 * own hide filter and calls {@link #heard}; the rule itself is {@link #request}. A new line stacks under the
 * sender's earlier ones ({@link WorldBubbles#stack}), up to {@link MinuitClient#chatBubbleMax()}. The player's own line shows too, and the bubble layer
 * already hides it in first person. Not API.
 */
public final class ChatBubbles {

    /** What the bubble says and for how long. */
    public record Request(String text, int lifeTicks) {
    }

    /** Characters kept, ellipsis included: three lines of the bubble's 150-pixel wrap. */
    public static final int MAX_CHARS = 90;
    /** Blocks between the camera and the sender beyond which a line gets no bubble. */
    public static final double MAX_DISTANCE = 32.0;
    public static final int LIFE_MIN_TICKS = 60;
    public static final int LIFE_MAX_TICKS = 200;

    /**
     * Set by the Fabric client on versions whose Fabric API has no chat event (1.16.5, 1.18.2): the mixin on
     * the game's Gui.handleChat then feeds {@link #heard}. Forge leaves it off, its own chat event already does.
     */
    public static volatile boolean fromGameChat;

    private ChatBubbles() {
    }

    /** Says the line over the sender's entity when the switch is on and {@link #request} gives a bubble. */
    public static void heard(int entityId, String senderName, String line, double distance) {
        if (!MinuitClient.chatBubbles()) {
            return;
        }
        Request request = request(senderName, line, distance);
        if (request != null) {
            WorldBubbles.stack(entityId, request.text(), request.lifeTicks(), BubbleStyle.CLASSIC,
                    MinuitClient.chatBubbleMax());
        }
    }

    /**
     * A player's chat line from a hook that sees the sender's id (Fabric 1.16.5, 1.18.2, 1.19.2): {@code speaker}
     * is the sender's entity id, or -1 when the sender is not in the camera's world; {@code hidden} is the game's own
     * filter (a blocked or hidden sender); {@code line} is the line as the chat box shows it, name included.
     */
    public static void heardFrom(int speaker, String senderName, boolean hidden, String line, double distance) {
        if (speaker >= 0 && !hidden) {
            heard(speaker, senderName, line, distance);
        }
    }

    /**
     * The bubble for a chat line as the chat box shows it ({@code <Steve> hi}, or a server's own
     * {@code Steve: hi}), or null: no sender, an empty line, a command echoed as text, or a sender
     * farther than {@link #MAX_DISTANCE}. Formatting codes are stripped; the text is cut at
     * {@link #MAX_CHARS} with an ellipsis; the life grows with the whole line's length between the floor and the ceiling.
     */
    public static Request request(String senderName, String line, double distance) {
        if (senderName == null || senderName.isEmpty() || line == null || distance > MAX_DISTANCE) {
            return null;
        }
        String body = body(senderName, stripCodes(line)).strip();
        if (body.isEmpty() || body.startsWith("/")) {
            return null;
        }
        String text = Bubble.clip(body, MAX_CHARS);
        return new Request(text, Maths.clamp(Bubble.lifeTicks(body.length(), 0), LIFE_MIN_TICKS, LIFE_MAX_TICKS));
    }

    /** The name in a vanilla chat line {@code <name> text}, or null; for 1.12.2, whose chat carries no sender id. */
    public static String senderOf(String line) {
        if (line == null) {
            return null;
        }
        String flat = stripCodes(line);
        int close = flat.indexOf("> ");
        return flat.startsWith("<") && close > 1 ? flat.substring(1, close) : null;
    }

    /** The line without the sender's name in front, whichever separator the server's format puts after it. */
    static String body(String name, String line) {
        int at = line.indexOf(name);
        if (at < 0 || at > 24) {
            return line;
        }
        String rest = line.substring(at + name.length());
        for (String separator : new String[] {"> ", "]: ", ": ", " » ", " > ", "] "}) {
            if (rest.startsWith(separator)) {
                return rest.substring(separator.length());
            }
        }
        return line;
    }

    private static String stripCodes(String line) {
        return line.replaceAll("§.", "");
    }
}
