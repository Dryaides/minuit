package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.draw.AsyncImage;

public interface TextureBridge {

    TextureBridge NONE = new TextureBridge() {
        @Override
        public void upload(AsyncImage target, String path, byte[] png) {
            target.failed();
        }

        @Override
        public void release(String texture) {
        }
    };

    void upload(AsyncImage target, String path, byte[] png);

    void release(String texture);
}
