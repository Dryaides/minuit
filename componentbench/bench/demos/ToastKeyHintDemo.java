package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.ToastComponent;
import dev.dryaides.minuit.widget.ToastSpec;

/** ToastSpec.keyHint (key caps along the card's bottom) and width (a card wider or narrower than 160). */
public final class ToastKeyHintDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("invitation with keys", 180, 48, s -> s.add(new ToastComponent(new Box("t", 8, 8, 160, 32),
                ToastSpec.of("Invitation", "Steve invites you").icon(ItemView.of("minecraft:cake"))
                        .keyHint("{J} Accept  {K} Decline"))));
        stage.state("wide card", 260, 48, s -> {
            s.add(new ToastComponent(new Box("t", 8, 8, 240, 32),
                ToastSpec.of("Trade offer", "A wandering trader sells Blue Ice for 6 emeralds").width(240)
                        .icon(ItemView.of("minecraft:emerald"))));
            s.waitMs(1700);
        });
        stage.state("accent frame", 180, 48, s -> s.add(new ToastComponent(new Box("t", 8, 8, 160, 32),
                ToastSpec.of("Team won", "Red takes the round").icon(ItemView.of("minecraft:red_banner"))
                        .accent(0xFFC0443C))));
        stage.state("narrow card", 120, 48, s -> {
            s.add(new ToastComponent(new Box("t", 8, 8, 100, 32),
                ToastSpec.of("Saved", "World backup done").width(100)));
            s.waitMs(1700);
        });
    }
}
