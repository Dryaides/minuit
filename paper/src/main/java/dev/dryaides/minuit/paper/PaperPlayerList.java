package dev.dryaides.minuit.paper;

import dev.dryaides.minuit.hud.PlayerList;
import dev.dryaides.minuit.hud.PlayerListServer;
import dev.dryaides.minuit.wire.Caps;
import dev.dryaides.minuit.wire.Channels;
import dev.dryaides.minuit.wire.Hello;
import dev.dryaides.minuit.wire.ServerHello;
import dev.dryaides.minuit.wire.WireException;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * minuit's player list card from a Paper plugin. {@link #of} registers {@code minuit:hud} and the hello it needs;
 * the plugin then shows cards through {@link #lists()}. A player whose client did not say {@code playerlist/1} gets
 * the game's own header and footer with the lines' words, and the first column's ints as the list objective.
 *
 * <p>The list objective lives on the player's scoreboard, which is the server's main one unless a plugin gave the
 * player their own: players who share a scoreboard see the same scores. The fallback only shows its own
 * {@value #OBJECTIVE} objective in the list slot when that slot is empty or already its own, never touches an objective
 * it did not register, and unregisters what it registered when the last player without minuit leaves and when the
 * plugin is disabled.
 */
public final class PaperPlayerList {

    static final String HELLO = Channels.NAMESPACE + ":" + Channels.HELLO;
    static final String HUD = Channels.NAMESPACE + ":" + Channels.HUD;
    /** The list objective of the vanilla fallback. */
    static final String OBJECTIVE = "minuit_list";

    private final Plugin plugin;
    private final Set<UUID> reads = ConcurrentHashMap.newKeySet();
    private final PlayerListServer<Player> lists;
    private final Set<Objective> owned = ConcurrentHashMap.newKeySet();

    PaperPlayerList(Plugin plugin, Messenger messenger) {
        this.plugin = plugin;
        this.lists = new PlayerListServer<Player>((player, bytes) -> player.sendPluginMessage(plugin, HUD, bytes),
                new Vanilla()).keyedBy(Player::getUniqueId);
        messenger.registerOutgoingPluginChannel(plugin, HELLO);
        messenger.registerOutgoingPluginChannel(plugin, HUD);
        messenger.registerIncomingPluginChannel(plugin, HELLO, (channel, player, bytes) -> hello(player, bytes));
    }

    /** Serves player list cards for {@code plugin}; call it once from {@code onEnable}, on the main thread. */
    public static PaperPlayerList of(Plugin plugin) {
        Server server = plugin.getServer();
        PaperPlayerList lists = new PaperPlayerList(plugin, server.getMessenger());
        server.getPluginManager().registerEvents(lists.new Events(), plugin);
        byte[] hello = new ServerHello(Hello.PROTOCOL, List.of(Caps.PLAYERLIST_1)).encode();
        for (Player player : server.getOnlinePlayers()) {
            if (player.getListeningPluginChannels().contains(HELLO)) {
                player.sendPluginMessage(plugin, HELLO, hello);
            }
        }
        return lists;
    }

    /** Each player's card; call it on the main thread. */
    public PlayerListServer<Player> lists() {
        return this.lists;
    }

    private void hello(Player player, byte[] bytes) {
        Runnable read = () -> {
            try {
                if (Hello.decode(bytes).caps().contains(Caps.PLAYERLIST_1)) {
                    this.reads.add(player.getUniqueId());
                    this.lists.hello(player);
                }
            } catch (WireException e) {
                this.plugin.getLogger().warning("Dropped a broken minuit hello from " + player.getName() + ": " + e.getMessage());
            }
        };
        Server server = this.plugin.getServer();
        if (server.isPrimaryThread()) {
            read.run();
        } else {
            server.getScheduler().runTask(this.plugin, read);
        }
    }

    void left(Player player) {
        this.lists.left(player);
        this.reads.remove(player.getUniqueId());
        for (Player other : this.plugin.getServer().getOnlinePlayers()) {
            if (other != player && !this.reads.contains(other.getUniqueId())) {
                return;
            }
        }
        dropOwned();
    }

    private void dropOwned() {
        for (Objective objective : this.owned) {
            try {
                objective.unregister();
            } catch (IllegalStateException alreadyGone) {
                // someone else unregistered it first
            }
        }
        this.owned.clear();
    }

    final class Events implements Listener {

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            left(event.getPlayer());
        }

        @EventHandler
        public void onDisable(PluginDisableEvent event) {
            if (event.getPlugin() == PaperPlayerList.this.plugin) {
                dropOwned();
            }
        }
    }

    private final class Vanilla implements PlayerListServer.Vanilla<Player> {

        @Override
        public boolean hasPlayerList(Player player) {
            return PaperPlayerList.this.reads.contains(player.getUniqueId());
        }

        @Override
        public void headerFooter(Player player, String header, String footer) {
            player.sendPlayerListHeaderAndFooter(Component.text(header), Component.text(footer));
        }

        @Override
        public void scores(Player player, String title, Map<UUID, Integer> scores) {
            Scoreboard board = player.getScoreboard();
            Objective objective = board.getObjective(OBJECTIVE);
            boolean ours = objective != null && PaperPlayerList.this.owned.contains(objective);
            if (objective != null && !ours) {
                return;
            }
            if (title == null) {
                if (ours) {
                    PaperPlayerList.this.owned.remove(objective);
                    objective.unregister();
                }
                return;
            }
            Objective holder = board.getObjective(DisplaySlot.PLAYER_LIST);
            if (!ListSlot.mayTake(holder == null ? null : holder.getName(), OBJECTIVE)) {
                return;
            }
            if (objective == null) {
                objective = board.registerNewObjective(OBJECTIVE, Criteria.DUMMY, Component.text(title));
                PaperPlayerList.this.owned.add(objective);
            }
            objective.setDisplaySlot(DisplaySlot.PLAYER_LIST);
            Server server = PaperPlayerList.this.plugin.getServer();
            for (Map.Entry<UUID, Integer> score : scores.entrySet()) {
                OfflinePlayer listed = server.getOfflinePlayer(score.getKey());
                if (listed.getName() != null) {
                    objective.getScore(listed).setScore(score.getValue());
                }
            }
        }
    }
}
