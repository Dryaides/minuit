package dev.dryaides.minuit.dev;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class DevMenus {

    public static final Identifier ID = Identifier.fromNamespaceAndPath("minuit", "dev_slots");

    public static final MenuType<DevSlotMenu> TYPE =
            new MenuType<>((id, inventory) -> new DevSlotMenu(DevMenus.TYPE, id, inventory), FeatureFlags.DEFAULT_FLAGS);

    public static final Identifier FOOTPRINT_ID = Identifier.fromNamespaceAndPath("minuit", "dev_footprint");

    public static final MenuType<DevFootprintMenu> FOOTPRINT_TYPE = new MenuType<>(
            (id, inventory) -> new DevFootprintMenu(DevMenus.FOOTPRINT_TYPE, id, inventory), FeatureFlags.DEFAULT_FLAGS);

    private DevMenus() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("minuit_devslots").then(Commands.literal("footprint").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new DevFootprintMenu(FOOTPRINT_TYPE, id, inventory, DevFootprintMenu.SHARED, true),
                    Component.literal("minuit dev footprint")));
            return 1;
        })).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new DevSlotMenu(TYPE, id, inventory, DevSlotMenu.SHARED),
                    Component.literal("minuit dev slots")));
            return 1;
        });
    }
}
