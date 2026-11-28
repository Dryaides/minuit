package dev.dryaides.minuit.internal.formui;

import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.form.CloseReason;
import dev.dryaides.minuit.wire.ByteReader;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.ScreenMessage;
import dev.dryaides.minuit.wire.WireException;

import java.util.function.Consumer;
import java.util.function.Function;

public final class FormClient {

    public interface Host {

        FormPanel show(ScreenMessage.Open open, Consumer<InputMessage> out);

        void hide(FormPanel panel);
    }

    private final Consumer<byte[]> send;
    private final Host host;
    private FormPanel shown;

    public FormClient(Consumer<byte[]> send, Host host) {
        this.send = send;
        this.host = host;
    }

    public static Theme theme(String screenId) {
        int colon = screenId.indexOf(':');
        String mod = colon > 0 ? screenId.substring(0, colon) : "minecraft";
        Theme own = Themes.registered(mod);
        return Themes.resolve(own.id().equals(mod) ? own : own.as(mod), Themes.choices().forMod(mod));
    }

    public FormPanel shown() {
        return this.shown;
    }

    public boolean receive(byte[] bytes) {
        ScreenMessage message;
        try {
            message = ScreenMessage.decode(bytes);
        } catch (WireException e) {
            refuse(bytes);
            return false;
        }
        if (message instanceof ScreenMessage.Open open) {
            if (this.shown != null) {
                this.shown.silence();
            }
            this.shown = this.host.show(open, input -> {
                if (input instanceof InputMessage.Closed && this.shown != null
                        && this.shown.session() == open.session()) {
                    this.shown = null;
                }
                this.send.accept(input.encode());
            });
        } else if (message instanceof ScreenMessage.Patch patch) {
            if (this.shown == null || this.shown.session() != patch.session()) {
                return false;
            }
            this.shown.apply(patch);
        } else if (message instanceof ScreenMessage.Close close) {
            if (this.shown == null || this.shown.session() != close.session()) {
                return false;
            }
            FormPanel gone = this.shown;
            this.shown = null;
            gone.silence();
            this.host.hide(gone);
        } else {
            throw new IllegalStateException(String.valueOf(message));
        }
        return true;
    }

    public void replaced() {
        if (this.shown != null) {
            FormPanel gone = this.shown;
            this.shown = null;
            gone.leave(CloseReason.REPLACED);
        }
    }

    private void refuse(byte[] bytes) {
        try {
            ByteReader in = new ByteReader(bytes);
            if (in.varint() == ScreenMessage.OPEN) {
                int session = in.varint();
                this.send.accept(new InputMessage.Closed(session, 1, CloseReason.INVALID).encode());
            }
        } catch (RuntimeException e) {
        }
    }
}
