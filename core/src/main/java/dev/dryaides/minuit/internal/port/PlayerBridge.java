package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.widget.PlayerEntry;
import dev.dryaides.minuit.widget.Span;

import java.util.List;

public interface PlayerBridge {

    PlayerBridge NONE = new PlayerBridge() {
        @Override
        public List<PlayerEntry> listed() {
            return List.of();
        }

        @Override
        public PlayerEntry self() {
            return null;
        }
    };

    List<PlayerEntry> listed();

    PlayerEntry self();

    int LIST_NONE = 0;
    int LIST_INTEGER = 1;
    int LIST_HEARTS = 2;

    default int listObjective() {
        return LIST_NONE;
    }

    default int listValue(PlayerEntry p) {
        return 0;
    }

    /**
     * {@code p}'s score as the list draws it: the plain yellow integer before number formats; from 1.20.3 the score's
     * or the objective's format (styled, fixed, blank) as its coloured runs. Null draws nothing.
     */
    default List<Span> listScore(PlayerEntry p) {
        return List.of(Span.rgb(Integer.toString(listValue(p)), 0xFFFF55));
    }
}
