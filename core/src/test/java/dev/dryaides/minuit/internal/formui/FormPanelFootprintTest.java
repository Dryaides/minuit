package dev.dryaides.minuit.internal.formui;

import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.form.Form;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.wire.FootprintWire;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A footprints move the server never answers: the piece shows moved, then snaps back once the wait runs out. */
class FormPanelFootprintTest {

    @AfterEach
    void realClock() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void anUnansweredMoveSnapsBackAfterTheWait() throws Exception {
        long[] now = {1_000};
        FormPanel panel = panel(now);
        FootprintGridComponent grid = (FootprintGridComponent) panel.widget("stash");
        grid.pick(0, 0);
        grid.drop(2, 0);
        now[0] += 1_000;
        panel.tick();
        // Within the wait the client shows its own move.
        assertEquals("minecraft:iron_sword", grid.model().pieceAt(2, 0).item().id());

        now[0] += FormPanel.MOVE_MS;
        panel.tick();
        FootprintGridComponent after = (FootprintGridComponent) panel.widget("stash");
        assertEquals(0, after.model().pieceAt(0, 1).col());
        assertNull(after.model().pieceAt(2, 0));
    }

    private static FormPanel panel(long[] now) throws Exception {
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(
                Path.of("src/main/resources/assets/minuit/minuit"), "minuit"), s -> { }));
        HostState.clock(() -> now[0]);
        FootprintWire.Piece sword = new FootprintWire.Piece("sword", 0, 0, 1, 2, false,
                new Image.Item("minecraft:iron_sword"), 1, 0, 0, Text.lit("Sword"), List.of());
        Form form = Form.custom("test:stash").footprints("stash", 4, 4, List.of(sword)).build();
        FormPanel panel = FormPanel.of(Themes.SLATE, (key, a) -> key, s -> 6 * s.length(), 427, 240,
                form.open(1), in -> { });
        return panel;
    }

    /** The server accepted the move and acked it without resending the pieces: the piece stays where the player put it. */
    @Test
    void anAckedMoveWithoutAPiecesPatchDoesNotSnapBack() throws Exception {
        long[] now = {1_000};
        FormPanel panel = panel(now);
        FootprintGridComponent grid = (FootprintGridComponent) panel.widget("stash");
        grid.pick(0, 0);
        grid.drop(2, 0);

        panel.apply(new dev.dryaides.minuit.wire.ScreenMessage.Patch(1, 1, List.of()));
        now[0] += FormPanel.MOVE_MS + 1_000;
        panel.tick();

        FootprintGridComponent after = (FootprintGridComponent) panel.widget("stash");
        assertEquals("minecraft:iron_sword", after.model().pieceAt(2, 0).item().id());
    }
}
