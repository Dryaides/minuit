package dev.dryaides.minuit.internal.formui;

import dev.dryaides.minuit.internal.port.ClientWire;
import dev.dryaides.minuit.wire.Channels;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.ScreenMessage;

import java.util.function.Consumer;

public final class ClientForms {

    private static volatile ClientWire wire = ClientWire.NONE;
    private static volatile FormClient.Host host = new FormClient.Host() {
        @Override
        public FormPanel show(ScreenMessage.Open open, Consumer<InputMessage> out) {
            return null;
        }

        @Override
        public void hide(FormPanel panel) {
        }
    };
    private static FormClient client = fresh();

    private ClientForms() {
    }

    public static void connect(ClientWire send, FormClient.Host screens) {
        wire = send;
        host = screens;
    }

    public static void screen(byte[] bytes) {
        client.receive(bytes);
    }

    public static void receive(String channel, byte[] bytes) {
        if (dev.dryaides.minuit.wire.Channels.HUD.equals(channel)) {
            hud(bytes);
        } else {
            screen(bytes);
        }
    }

    public static void hud(byte[] bytes) {
        dev.dryaides.minuit.internal.ServerPlayerList.receive(bytes,
                dev.dryaides.minuit.internal.port.Platform::note);
    }

    public static void left() {
        client = fresh();
        dev.dryaides.minuit.internal.ServerPlayerList.left();
    }

    public static FormClient client() {
        return client;
    }

    private static FormClient fresh() {
        return new FormClient(bytes -> wire.send(Channels.INPUT, bytes), new FormClient.Host() {
            @Override
            public FormPanel show(ScreenMessage.Open open, Consumer<InputMessage> out) {
                return host.show(open, out);
            }

            @Override
            public void hide(FormPanel panel) {
                host.hide(panel);
            }
        });
    }
}
