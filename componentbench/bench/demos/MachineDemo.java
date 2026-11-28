package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PlayerInventoryComponent;
import dev.dryaides.minuit.widget.ProcessComponent;
import dev.dryaides.minuit.widget.SideRailComponent;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.SlotLayout;
import dev.dryaides.minuit.widget.SpecialSlot;
import dev.dryaides.minuit.widget.TankGaugeComponent;
import java.util.ArrayList;
import java.util.List;

/** The tech machine screen: energy and fluid gauges, furnace arrow and flame, a 26 px result slot, upgrade slots. */
public final class MachineDemo implements Demo {
    private static final Box PANEL = new Box("panel", 8, 4, 176, 166);
    private static final int OX = PANEL.x();
    private static final int OY = PANEL.y();
    private static final int INV_TOP = 84;

    @Override
    public void states(Stage stage) {
        stage.state("running", 230, 174, s -> machine(s));
        stage.state("tank tooltip", 230, 174, s -> {
            machine(s);
            s.move(OX + 138, OY + 50);
        });
        stage.state("idle, empty", 230, 174, s -> machine(s, 0, 0, 0F, 0F));
    }

    private static void machine(Scene s) {
        machine(s, 60_000, 3_250, 0.68F, 0.8F);
    }

    private static void machine(Scene s, long energy, long fluid, float progress, float burn) {
        s.noSurface();
        s.paint((d, theme) -> {
            Palette p = theme.palette();
            theme.frame().panel(d, p, PANEL.x(), PANEL.y(), PANEL.w(), PANEL.h());
            d.text("Induction Smelter", OX + 8, OY + 6, p.text());
            d.text(progress > 0 ? "Running" : "Idle", OX + 128, OY + 6, p.textSoft());
            d.text(progress > 0 ? "120 FE/t" : "0 FE/t", OX + 30, OY + 60, p.text());
            d.text(Math.round(progress * 100) + "%", OX + 100, OY + 60, p.text());
            d.text("Inventory", OX + 8, OY + INV_TOP - SlotLayout.LABEL_GAP, p.text());
        });
        s.add(new TankGaugeComponent(new Box("fe", OX + 8, OY + 16, 14, 52), 100_000, AmountFormat.FE)
                .name("Energy").fill(0xFFD83A24).striped().ticks(25_000).amount(energy));
        s.add(new TankGaugeComponent(new Box("tank", OX + 134, OY + 16, 14, 52), 8_000, AmountFormat.MB)
                .name("Molten Iron").fill(0xFFE8782A).ticks(1_000).amount(fluid));
        s.add(new SlotComponent(new Box("in1", OX + 30, OY + 17, 18, 18))
                .item(ItemView.of("minecraft:raw_iron", 12)));
        s.add(new SlotComponent(new Box("in2", OX + 30, OY + 38, 18, 18))
                .item(ItemView.of("minecraft:sand", 3)));
        ProcessComponent arrow = s.add(new ProcessComponent(new Box("arrow", OX + 56, OY + 35, 22, 15),
                ProcessComponent.Kind.ARROW));
        arrow.fraction(progress);
        s.add(new SlotComponent(new Box("out", OX + 84, OY + 29, 26, 26))
                .large().item(ItemView.of("minecraft:iron_ingot", 7)));
        s.add(new SlotComponent(new Box("by", OX + 112, OY + 33, 18, 18))
                .item(ItemView.of("minecraft:gravel", 2)));
        ProcessComponent flame = s.add(new ProcessComponent(new Box("flame", OX + 134, OY + 70, 14, 14),
                ProcessComponent.Kind.FLAME));
        flame.fraction(burn);
        flame.color(0xFFE8782A);
        ItemView speed = ItemView.of("minecraft:redstone");
        s.add(new SpecialSlot(new Box("up1", OX + 152, OY + 17, 18, 18)).ghostItem(speed)
                .item(ItemView.of("minecraft:redstone", 2)));
        s.add(new SpecialSlot(new Box("up2", OX + 152, OY + 38, 18, 18)).ghostItem(speed));
        List<ItemView> all = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            all.add(null);
        }
        all.set(0, ItemView.of("minecraft:iron_sword"));
        all.set(2, ItemView.of("minecraft:bread", 9));
        all.set(10, ItemView.of("minecraft:raw_iron", 40));
        s.add(new PlayerInventoryComponent(SlotLayout.playerInventory("inv", OX + 8, OY + INV_TOP))
                .items(all));
        s.add(new SideRailComponent(PANEL, SideRailComponent.Edge.RIGHT)
                .action(Icon.SORT, "Redstone mode", () -> { })
                .action(Icon.WRENCH, "Side config", () -> { }));
    }
}
