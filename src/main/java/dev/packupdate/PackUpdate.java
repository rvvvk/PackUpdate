package dev.packupdate;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PackUpdate extends JavaPlugin implements Listener {
    // Fixed ID, so a new version replaces the old one on the client
    private static final UUID PACK_ID =
            UUID.nameUUIDFromBytes("packupdate".getBytes(StandardCharsets.UTF_8));

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final AtomicBoolean checking = new AtomicBoolean();
    private String url;
    private byte[] hash; // main thread only

    @Override
    public void onEnable() {
        saveDefaultConfig();
        url = getConfig().getString("pack-url", "");
        long ticks = Math.max(30, getConfig().getLong("check-interval-seconds", 300)) * 20;
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, this::check, 0, ticks);
    }

    // Runs off the main thread so the server never stalls
    private void check() {
        if (!checking.compareAndSet(false, true)) return;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(60)).build();
            HttpResponse<InputStream> response =
                    http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode());
                }
                MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1; ) sha1.update(buffer, 0, n);
                byte[] latest = sha1.digest();
                Bukkit.getScheduler().runTask(this, () -> apply(latest));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            getLogger().warning("Could not check the pack: " + e.getMessage());
        } finally {
            checking.set(false);
        }
    }

    private void apply(byte[] latest) {
        if (Arrays.equals(hash, latest)) return;
        boolean first = hash == null;
        hash = latest;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (first) send(player); // joined before the first check finished
            else ask(player);
        }
    }

    private void ask(Player player) {
        player.sendMessage(Component.text("The resource pack was updated. ", NamedTextColor.YELLOW)
                .append(Component.text("[Update now]", NamedTextColor.GREEN)
                        .clickEvent(ClickEvent.runCommand("/packupdate accept")))
                .append(Component.text(" "))
                .append(Component.text("[Later]", NamedTextColor.GRAY)
                        .clickEvent(ClickEvent.runCommand("/packupdate later"))));
    }

    private void send(Player player) {
        player.addResourcePack(PACK_ID, url, hash, (String) null, false);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (hash != null) send(event.getPlayer());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) return false;
        switch (args[0].toLowerCase()) {
            case "accept" -> {
                if (sender instanceof Player player && hash != null) send(player);
            }
            case "later" -> sender.sendMessage("OK, you'll get it next time you join.");
            case "check" -> {
                if (!sender.hasPermission("packupdate.admin")) {
                    sender.sendMessage("No permission.");
                } else {
                    Bukkit.getScheduler().runTaskAsynchronously(this, this::check);
                    sender.sendMessage("Checking for a new pack...");
                }
            }
            default -> { return false; }
        }
        return true;
    }
}
