package dev.dryaides.minuit.testplugin;

import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.hud.PlayerList;
import dev.dryaides.minuit.hud.PlayerListServer;
import dev.dryaides.minuit.paper.PaperPlayerList;
import dev.dryaides.minuit.wire.Caps;
import dev.dryaides.minuit.wire.Hello;
import dev.dryaides.minuit.wire.WireException;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manual test of lot P5: on join each player gets a replacing minuit card. Every line it logs starts with
 * {@code [mpl-test]}. Commands: /mpl on, /mpl off, /mpl header text, /mpl format integer|fixed|blank|styled.
 */
public final class PlayerListTestPlugin extends JavaPlugin implements Listener {

    private static final String TAG = "[mpl-test] ";
    private static final String HELLO = "minuit:hello";
    private static final String COLUMN = "score";

    private PlayerListServer<Player> lists;
    private final Set<UUID> minuit = ConcurrentHashMap.newKeySet();
    private final Set<UUID> on = ConcurrentHashMap.newKeySet();
    private String headerText = "Test server";
    private String format = "integer";

    @Override
    public void onEnable() {
        this.lists = PaperPlayerList.of(this).lists();
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getMessenger().registerIncomingPluginChannel(this, HELLO, (channel, player, bytes) -> answered(player, bytes));
        getLogger().info(TAG + "enabled, PaperPlayerList registered");
    }

    private void answered(Player player, byte[] bytes) {
        try {
            Hello hello = Hello.decode(bytes);
            boolean has = hello.caps().contains(Caps.PLAYERLIST_1);
            if (has) {
                this.minuit.add(player.getUniqueId());
            }
            getLogger().info(TAG + "answer from " + player.getName() + " caps=" + hello.caps() + " playerlist=" + has);
        } catch (WireException e) {
            getLogger().info(TAG + "answer from " + player.getName() + " broken: " + e.getMessage());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.on.add(player.getUniqueId());
        getServer().getScheduler().runTask(this, () -> {
            sendCard(player);
            sendValuesToAll();
        });
        getServer().getScheduler().runTaskLater(this, () -> getLogger().info(TAG + "route " + player.getName() + " -> "
                + (this.minuit.contains(player.getUniqueId()) ? "minuit-card" : "vanilla-fallback")
                + " channels=" + player.getListeningPluginChannels()), 60L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.on.remove(event.getPlayer().getUniqueId());
        this.minuit.remove(event.getPlayer().getUniqueId());
        getServer().getScheduler().runTask(this, this::sendValuesToAll);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return false;
        }
        switch (args[0]) {
            case "on" -> {
                for (Player p : getServer().getOnlinePlayers()) {
                    this.on.add(p.getUniqueId());
                    sendCard(p);
                }
                sendValuesToAll();
            }
            case "off" -> {
                for (Player p : getServer().getOnlinePlayers()) {
                    this.on.remove(p.getUniqueId());
                    this.lists.clear(p);
                    getLogger().info(TAG + "request clear -> " + p.getName());
                }
            }
            case "header" -> {
                this.headerText = String.join(" ", List.of(args).subList(1, args.length));
                resend();
            }
            case "format" -> {
                if (args.length < 2 || !Set.of("integer", "fixed", "blank", "styled").contains(args[1])) {
                    return false;
                }
                this.format = args[1];
                resend();
            }
            default -> {
                return false;
            }
        }
        sender.sendMessage("[mpl-test] ok: header=" + this.headerText + " format=" + this.format);
        return true;
    }

    private void resend() {
        for (Player p : getServer().getOnlinePlayers()) {
            if (this.on.contains(p.getUniqueId())) {
                sendCard(p);
            }
        }
        sendValuesToAll();
    }

    /** Three colours on the first header line, a plain second line, two colours in the footer. */
    private PlayerList card() {
        return PlayerList.replacing()
                .header(PlayerList.Line.of(
                        new PlayerList.Words(new Text.Tr("mpl.h1", this.headerText, List.of(), Text.Style.ACCENT)),
                        new PlayerList.Words(new Text.Tr("mpl.h2", " | warn", List.of(), Text.Style.WARN)),
                        new PlayerList.Words(new Text.Tr("mpl.h3", " | good", List.of(), Text.Style.GOOD))))
                .header(PlayerList.Line.of(Text.lit("second header line, plain")))
                .column(new PlayerList.Column(COLUMN, Text.Style.GOOD, null))
                .footer(PlayerList.Line.of(
                        new PlayerList.Words(new Text.Tr("mpl.f1", "footer muted", List.of(), Text.Style.MUTED)),
                        new PlayerList.Words(new Text.Tr("mpl.f2", " | bad", List.of(), Text.Style.BAD))))
                .build();
    }

    private void sendCard(Player player) {
        this.lists.show(player, card());
        getLogger().info(TAG + "request card -> " + player.getName() + " replace=true format=" + this.format
                + " clientSaidPlayerlist=" + this.minuit.contains(player.getUniqueId()));
    }

    private void sendValuesToAll() {
        List<PlayerList.Value> values = new ArrayList<>();
        for (Player p : getServer().getOnlinePlayers()) {
            values.add(value(p));
        }
        for (Player p : getServer().getOnlinePlayers()) {
            if (this.on.contains(p.getUniqueId())) {
                this.lists.values(p, values);
                getLogger().info(TAG + "request values -> " + p.getName() + " n=" + values.size() + " format=" + this.format);
            }
        }
    }

    private PlayerList.Value value(Player p) {
        int n = p.getName().length() * 7;
        return switch (this.format) {
            case "fixed" -> new PlayerList.Said(p.getUniqueId(), COLUMN, Text.lit("fixed " + n));
            case "blank" -> new PlayerList.Said(p.getUniqueId(), COLUMN, Text.lit(""));
            case "styled" -> new PlayerList.Said(p.getUniqueId(), COLUMN, new Text.Tr("mpl.v", "styled " + n, List.of(), Text.Style.BAD));
            default -> new PlayerList.Number(p.getUniqueId(), COLUMN, n);
        };
    }
}
