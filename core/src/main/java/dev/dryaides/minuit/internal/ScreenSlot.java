package dev.dryaides.minuit.internal;

// Set in init and cleared in removed, both on the render thread.
public class ScreenSlot<P, S extends ScreenSlot.Page<P>> {

    public interface Page<P> {
        boolean isSame(P page);
    }

    private S screen;

    public void set(S opened) {
        this.screen = opened;
    }

    public void clear(S closing) {
        if (this.screen == closing) {
            this.screen = null;
        }
    }

    public S get() {
        return this.screen;
    }

    public S showing(P page) {
        S current = this.screen;
        return current != null && current.isSame(page) ? current : null;
    }
}
