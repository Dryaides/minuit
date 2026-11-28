package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.HudPlaces;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor on the game's layer at 640x360, an event log with no line yet at the bottom right. */
class HudEditorTest {

    private HudPlaces was;
    private HudEventLog events;
    private HudEditor editor;
    private final VanillaHud hud = new VanillaHud().guiWidth(640).guiHeight(360);

    @BeforeEach
    void open() {
        this.was = HostState.hudPlaces();
        HostState.hudPlaces(HudPlaces.memory());
        HudLayer.main().placesChanged();
        this.events = HudLayer.main().add(new HudEventLog("test", "events", HudAnchor.BOTTOM_RIGHT));
        frame();
        this.editor = new HudEditor(Themes.VANILLA, (key, args) -> key, 640, 360, 1F, null, null, id -> id, () -> { });
        frame();
    }

    @AfterEach
    void close() {
        this.editor.cancel();
        HudLayer.main().remove("test", "events");
        HostState.hudPlaces(this.was);
    }

    private void frame() {
        // GUI scale 2 on a 1280x720 window, which allows 3 at most.
        HudLayer.main().render(new HudLayerTest.Blank() {
            @Override
            public int guiScale() {
                return 2;
            }
        }, this.hud, 0F);
    }

    private double cx() {
        return this.events.x() + this.events.bw / 2.0;
    }

    private double cy() {
        return this.events.y() + this.events.bh / 2.0;
    }

    @Test
    void anEmptyPartOpensItsMenuEvenAfterTheToolbarWasDragged() {
        this.editor.mouseClicked(cx(), cy(), 1);
        assertTrue(this.editor.menuOpen(), "before any toolbar drag");
        this.editor.keyPressed(InputKey.ESCAPE, false);
        Box bar = this.editor.widgets().get(0).box();
        assertTrue(this.editor.mouseClicked(bar.x() + 30, bar.y() + 6, 0), "the toolbar's title bar takes the press");
        this.editor.mouseDragged(bar.x() + 40, bar.y() + 40, 0, 10, 34);
        this.editor.mouseReleased(bar.x() + 40, bar.y() + 40, 0);
        this.editor.mouseClicked(cx(), cy(), 1);
        assertTrue(this.editor.menuOpen(), "after a toolbar drag");
    }

    @Test
    void theToolbarOpensClearOfAPartAtTheTopCentre() {
        this.editor.cancel();
        HudPart compass = HudLayer.main().add(new HudEventLog("test", "compass", HudAnchor.TOP_CENTER));
        try {
            frame();
            this.editor = new HudEditor(Themes.VANILLA, (key, args) -> key, 640, 360, 1F, null, null, id -> id, () -> { });
            frame();
            this.editor.drawBackground(new HudLayerTest.Blank(), 0, 0);
            Box bar = this.editor.widgets().get(0).box();
            assertTrue(bar.y() >= compass.y() + compass.bh || bar.y() + bar.h() <= compass.y(), bar + " over " + compass.y());
        } finally {
            HudLayer.main().remove("test", "compass");
        }
    }

    @Test
    void wheelStepsOnAnEmptyPartStopAtTheWindowsLargestScale() {
        this.editor.mouseScrolled(cx(), cy(), 1);
        frame();
        assertEquals(105, this.events.bw);
        for (int i = 0; i < 3; i++) {
            this.editor.mouseScrolled(cx(), cy(), 1);
            frame();
        }
        assertEquals(1, HostState.hudPlaces().get("test", "events").steps());
        assertEquals(105, this.events.bw);
    }
}
