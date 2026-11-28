package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudRewardReveal;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.RewardReveal;

/** A crate opening on the HUD: the shake, the lines counting up, five crates folded into one list. */
public final class HudRewardRevealDemo implements Demo {

    private static RewardReveal goldCrate() {
        return RewardReveal.of("Gold crate").container(ItemView.of("minecraft:bundle"))
                .amount(ItemView.of("minecraft:gold_nugget"), "Coins", 1250, "$")
                .amount(ItemView.of("minecraft:diamond"), "Diamonds", 3, "")
                .amount(ItemView.of("minecraft:enchanted_book"), "Mending books", 1, "");
    }

    private static HudPart[] reveal() {
        return new HudPart[] {new HudRewardReveal("demo", "reward", HudAnchor.CENTER)};
    }

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "crate shaking", 300, HudRewardRevealDemo::reveal,
                p -> ((HudRewardReveal) p[0]).show(goldCrate()));
        HudFrames.frame(stage, "lines counting up", 950, HudRewardRevealDemo::reveal,
                p -> ((HudRewardReveal) p[0]).show(goldCrate()));
        HudFrames.frame(stage, "skipped to the end", 100, HudRewardRevealDemo::reveal,
                p -> ((HudRewardReveal) p[0]).show(goldCrate()).skip());
        HudFrames.frame(stage, "five crates as one list", 100, HudRewardRevealDemo::reveal, p -> {
            HudRewardReveal r = (HudRewardReveal) p[0];
            for (int i = 0; i < 5; i++) {
                r.show(goldCrate());
            }
            r.show(RewardReveal.of("Iron crate").container(ItemView.of("minecraft:bundle"))
                    .line(ItemView.of("minecraft:iron_ingot", 16), "16 Iron Ingots")
                    .line(ItemView.of("minecraft:name_tag"), "Name Tag")
                    .line(ItemView.of("minecraft:saddle"), "Saddle")
                    .line(ItemView.of("minecraft:golden_apple"), "Golden Apple"));
            r.skip();
        });
        HudFrames.frame(stage, "no container, list at once", 200, HudRewardRevealDemo::reveal,
                p -> ((HudRewardReveal) p[0]).show(RewardReveal.of("Quest done")
                        .amount(ItemView.of("minecraft:experience_bottle"), "Experience", 340, "XP")
                        .line(ItemView.of("minecraft:emerald", 5), "5 Emeralds")));
    }
}
