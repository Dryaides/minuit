package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PanelFocusTest {

    @Test
    void oneEscapeClosesAfterAClickOnAWidgetThatTakesTheKeyboard() {
        BaseComponent list = new BaseComponent(new Box("list", 0, 0, 200, 60)) {
            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            }

            @Override
            protected boolean takesFocus() {
                return true;
            }
        };
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(list);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        panel.mouseClicked(10, 10, 0);
        assertEquals(list, panel.focus());
        // false tells the host nothing used the key: it closes the screen on this first press
        assertEquals(false, panel.keyPressed(InputKey.ESCAPE, false));
    }

    @Test
    void aClickOnAWindowOverAFieldDoesNotFocusTheField() {
        TextFieldComponent field = new TextFieldComponent(new Box("f", 10, 10, 100, 20), "", t -> { });
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(field);
                // a plain card drawn over the field, taking no keyboard
                add(new BaseComponent(new Box("w", 0, 0, 200, 100)) {
                    @Override
                    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
                    }
                });
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        panel.mouseClicked(20, 20, 0);
        assertEquals(null, panel.focus());
    }

    @Test
    void onlyAFocusedCapturingWidgetGetsRawKeys() {
        List<KeyPress> got = new ArrayList<>();
        class Field extends BaseComponent {
            final boolean captures;

            Field(Box box, boolean captures) {
                super(box);
                this.captures = captures;
            }

            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            }

            @Override
            protected boolean takesFocus() {
                return true;
            }

            @Override
            protected boolean capturesKeys() {
                return this.captures;
            }

            @Override
            public boolean keyCaptured(KeyPress key) {
                got.add(key);
                return true;
            }
        }
        Field plain = new Field(new Box("p", 0, 0, 50, 20), false);
        Field binder = new Field(new Box("b", 0, 40, 50, 20), true);
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(plain);
                add(binder);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        KeyPress r = KeyPress.key(82, 19);
        panel.focus(plain);
        assertEquals(false, panel.rawKey(r));
        panel.focus(binder);
        assertEquals(true, panel.rawKey(r));
        assertEquals(List.of(r), got);
    }

    @Test
    void spaceAfterCursorToPressesThatWidgetNotTheOneTheKeysWereOn() {
        // FormSummary.focusFirst puts the keys on a checkbox; Space must tick it, not re-run the summary's jump.
        List<String> pressed = new ArrayList<>();
        class Toggle extends BaseComponent {
            final String id;

            Toggle(String id, int y) {
                super(new Box(id, 0, y, 50, 20));
                this.id = id;
            }

            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            }

            @Override
            protected boolean navigable() {
                return true;
            }

            @Override
            protected boolean activate() {
                pressed.add(this.id);
                return true;
            }
        }
        Toggle summary = new Toggle("summary", 0);
        Toggle check = new Toggle("check", 40);
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(summary);
                add(check);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        panel.keyPressed(InputKey.TAB, false);
        panel.cursorTo(check);
        panel.keyPressed(InputKey.SPACE, false);
        assertEquals(List.of("check"), pressed);
    }

    /** The demo's case: a scene widget hands keys to the panel inside it; Escape leaves the field, then goes back. */
    @Test
    void escapeLeavesTheInnerFieldThenGoesBackThroughAWidgetThatPassesKeys() {
        TextFieldComponent field = new TextFieldComponent(new Box("f", 10, 10, 100, 20), "", t -> { });
        PanelComponent inner = new PanelComponent(null, null, 0, 0) {
            {
                add(field);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        BaseComponent stage = new BaseComponent(new Box("s", 0, 30, 200, 70)) {
            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            }

            @Override
            protected boolean takesFocus() {
                return true;
            }

            @Override
            protected boolean passesKeys() {
                return true;
            }

            @Override
            public boolean keyPressed(InputKey key, boolean shift) {
                return inner.keyPressed(key, shift);
            }
        };
        List<String> went = new ArrayList<>();
        PanelComponent outer = new PanelComponent(null, (k, a) -> k, 0, 0) {
            {
                add(stage);
                addBack(() -> went.add("back"));
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        outer.focus(stage);
        inner.focus(field);
        outer.keyPressed(InputKey.ESCAPE, false);
        assertEquals(List.of("back"), went);
    }

    @Test
    void aFieldInsideAStripTakesTheKeyboardAndTheTyping() {
        SettingsPanel.Strip strip = new SettingsPanel.Strip(new Box("strip", 0, 0, 200, 20));
        TextFieldComponent field = strip.add(new TextFieldComponent(new Box("f", 0, 0, 80, 14), "", t -> { }));
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(strip);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        panel.mouseClicked(10, 10, 0);
        for (char c : "#ff8800".toCharArray()) {
            panel.charTyped(c);
        }
        assertEquals("#ff8800", field.text());
    }

    @Test
    void selectAllInAFieldOfAStripLetsTypingReplaceAFullText() {
        TextFieldComponent field = new TextFieldComponent(new Box("hex", 0, 0, 100, 14), "#3366cc", t -> { })
                .maxLength(7);
        SettingsPanel.Strip strip = new SettingsPanel.Strip(new Box("strip", 0, 0, 200, 14));
        strip.add(field);
        PanelComponent panel = new PanelComponent(null, null, 0, 0) {
            {
                add(strip);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        panel.mouseClicked(50, 7, 0);
        panel.keyPressed(InputKey.SELECT_ALL, false);
        "#CC3366".codePoints().forEach(panel::charTyped);
        assertEquals("#CC3366", field.text());
    }
}
