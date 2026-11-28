package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.DividerComponent;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette.Role;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipCardComponent;

/** A tip drawn in place as a card, for an item detail or a perk; and the ornament rule of DividerComponent. */
public final class TipCardDemo implements Demo {
    private static Tip perk(String name, String item, String effect, boolean owned) {
        Tip.Builder b = Tip.card().title(name)
                .line(ItemView.of("minecraft:" + item), Span.of(effect, Role.TEXT));
        b.line(owned ? Span.chip("OWNED", Role.GOOD) : Span.of("Costs 3 skill points", Role.TEXT_SOFT));
        return b.build();
    }

    @Override
    public void states(Stage stage) {
        stage.state("item detail in place", 214, 204, s -> s.add(new TipCardComponent(new Box("c", 8, 8, 0, 0), TooltipCardDemo.setBonus())));
        stage.state("perk cards side by side", 284, 54, s -> {
            s.add(new TipCardComponent(new Box("a", 8, 8, 0, 0), perk("Miner", "iron_pickaxe", "Ores drop one more", true)));
            s.add(new TipCardComponent(new Box("b", 140, 8, 0, 0), perk("Angler", "fishing_rod", "Bites come 20% sooner", false)));
        });
        stage.state("ornament rule", 200, 40, s -> {
            s.add(new DividerComponent(new Box("d", 8, 10, 184, 9)).ornament(true));
            s.add(new DividerComponent(new Box("e", 8, 24, 184, 9), "Chapter II"));
        });
    }
}
