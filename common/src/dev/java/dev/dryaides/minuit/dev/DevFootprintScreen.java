package dev.dryaides.minuit.dev;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.PlayerInventoryComponent;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class DevFootprintScreen extends MinuitContainerScreen<DevFootprintMenu> {

    public DevFootprintScreen(DevFootprintMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DevFootprintMenu.WIDTH, DevFootprintMenu.HEIGHT);
    }

    @Override
    protected PanelComponent build(int leftPos, int topPos) {
        DevFootprintMenu m = this.menu;
        return new PanelComponent(Themes.byId("minuit"), I18n::get, leftPos, topPos) {
            {
                add(new FootprintGridComponent(at(DevFootprintMenu.GRID), DevFootprintMenu.COLS, DevFootprintMenu.ROWS)
                        .rules(new FootprintRules<ItemView>() {
                            @Override
                            public Size size(ItemView item) {
                                return DevFootprintMenu.size(item.id());
                            }

                            @Override
                            public boolean stacks(ItemView held, ItemView placed) {
                                return held.id().equals(placed.id());
                            }
                        })
                        .menu(0, m.footprints::turned, m.footprints::carriedTurned));
                add(new PlayerInventoryComponent(at(DevFootprintMenu.INV)));
            }

            @Override
            public int width() {
                return DevFootprintMenu.WIDTH;
            }

            @Override
            public int height() {
                return DevFootprintMenu.HEIGHT;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
                this.theme.frame().panel(d, this.theme.palette(), this.left, this.top, width(), height());
            }
        };
    }
}
