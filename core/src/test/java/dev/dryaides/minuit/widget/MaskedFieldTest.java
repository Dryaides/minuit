package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MaskedFieldTest {

    /** A password field: the screen never shows the secret and the clipboard never receives it. */
    @Test
    void maskedFieldDrawsNoCharacterAndCopiesNothing() {
        List<String> drawn = new ArrayList<>();
        Draw d = new Draw() {
            @Override
            protected void rect(int x0, int y0, int x1, int y1, int argb) {
            }

            @Override
            protected void string(String text, int x, int y, int argb) {
                drawn.add(text);
            }

            @Override
            public int width(String text) {
                return 6 * text.codePointCount(0, text.length());
            }

            @Override
            public String cut(String text, int maxWidth) {
                return text.substring(0, Math.min(text.length(), maxWidth / 6));
            }

            @Override
            public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
            }

            @Override
            protected void pushPose(float x, float y, float scale) {
            }

            @Override
            protected void popPose() {
            }

            @Override
            public void scissor(int x0, int y0, int x1, int y1) {
            }

            @Override
            public void endScissor() {
            }

            @Override
            public void tooltip(java.util.List<String> lines, int x, int y) {
            }
        };
        TextFieldComponent.Clipboard was = TextFieldComponent.clipboard();
        List<String> copied = new ArrayList<>();
        TextFieldComponent.clipboard(new TextFieldComponent.Clipboard() {
            @Override
            public String get() {
                return "";
            }

            @Override
            public void set(String text) {
                copied.add(text);
            }
        });
        try {
            TextFieldComponent f = new TextFieldComponent(new Box("pw", 0, 0, 120, 16), "hunter2", t -> { }).masked(true);
            f.draw(d, Themes.defaultTheme(), -1, -1, 1F);
            f.keyPressed(InputKey.SELECT_ALL, false);
            f.draw(d, Themes.defaultTheme(), -1, -1, 1F);
            for (String s : drawn) {
                for (char c : "hunter2".toCharArray()) {
                    assertFalse(s.indexOf(c) >= 0, "drew '" + c + "' in \"" + s + "\"");
                }
            }
            f.keyPressed(InputKey.COPY, false);
            f.keyPressed(InputKey.CUT, false);
            assertEquals(List.of(), copied);
            assertEquals("hunter2", f.text());
        } finally {
            TextFieldComponent.clipboard(was);
        }
    }
}
