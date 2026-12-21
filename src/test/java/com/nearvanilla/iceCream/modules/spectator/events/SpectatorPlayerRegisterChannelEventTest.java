package com.nearvanilla.iceCream.modules.spectator.events;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import com.nearvanilla.iceCream.modules.spectator.AutoSpectator;
import com.nearvanilla.iceCream.modules.spectator.SpectatorModule;
import com.nearvanilla.iceCream.modules.spectator.SpectatorUtils;
import com.nearvanilla.iceCream.modules.staffMode.StaffModeModule;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * The proxy registers the spectator channel only after the player has joined, and Paper drops
 * messages sent on it before then, so the proxy is told whether to hide the player once it listens.
 */
class SpectatorPlayerRegisterChannelEventTest {
  private static final long THIRTY_ONE_MINUTES = 31 * 60 * 1000L;

  /** A hidden state sent to the proxy. */
  private record Sent(String uuid, boolean hidden) {}

  /** A player behind the proxy, recording the hidden states it is sent. */
  private static class ProxiedPlayer extends PlayerMock {
    final List<Sent> sent = new ArrayList<>();

    ProxiedPlayer(ServerMock server) {
      super(server, "Staff", UUID.randomUUID());
    }

    @Override
    public void sendPluginMessage(
        @NotNull Plugin source, @NotNull String channel, byte @NotNull [] message) {
      if (!SpectatorUtils.SPECTATOR_CHANNEL.equals(channel)) return;
      ByteArrayDataInput in = ByteStreams.newDataInput(message);
      sent.add(new Sent(in.readUTF(), in.readBoolean()));
    }
  }

  private ServerMock server;
  private ProxiedPlayer player;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    SpectatorModule.SPECTATOR_TOGGLE_KEY = new NamespacedKey("icecream", "spectator.enabled");
    SpectatorModule.AUTO_SPECTATOR_KEY = new NamespacedKey("icecream", "spectator.auto_enabled");
    SpectatorModule.LAST_QUIT_KEY = new NamespacedKey("icecream", "spectator.last_quit");
    SpectatorModule.HIDDEN_SINCE_KEY = new NamespacedKey("icecream", "spectator.hidden_since");
    StaffModeModule.STAFF_MODE_TOGGLE_KEY = new NamespacedKey("icecream", "staff_mode.enabled");
    AutoSpectator.configure(true, 30);

    player = new ProxiedPlayer(server);
    server.addPlayer(player);
    server
        .getPluginManager()
        .registerEvents(new SpectatorPlayerRegisterChannelEvent(), MockBukkit.createMockPlugin());
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
    SpectatorModule.SPECTATOR_TOGGLE_KEY = null;
    SpectatorModule.AUTO_SPECTATOR_KEY = null;
    SpectatorModule.LAST_QUIT_KEY = null;
    SpectatorModule.HIDDEN_SINCE_KEY = null;
    StaffModeModule.STAFF_MODE_TOGGLE_KEY = null;
  }

  private void proxyListensOn(String channel) {
    server.getPluginManager().callEvent(new PlayerRegisterChannelEvent(player, channel));
  }

  /** Issue 141: the staff member quit while visible, so the proxy has not hidden them yet. */
  @Test
  void autoSpectatedStaffAreHiddenOnTheProxyOnceItListens() {
    player.addAttachment(MockBukkit.createMockPlugin(), AutoSpectator.PERMISSION, true);
    AutoSpectator.toggleAuto(player);
    player
        .getPersistentDataContainer()
        .set(
            SpectatorModule.LAST_QUIT_KEY,
            PersistentDataType.LONG,
            System.currentTimeMillis() - THIRTY_ONE_MINUTES);
    new AutoSpectatorListener().onPlayerJoin(new PlayerJoinEvent(player, Component.text("joined")));

    proxyListensOn(SpectatorUtils.SPECTATOR_CHANNEL);

    assertEquals(List.of(new Sent(player.getUniqueId().toString(), true)), player.sent);
  }

  /** Clears a hidden state the proxy kept from a session whose flag was cleared while offline. */
  @Test
  void visiblePlayersAreShownOnTheProxyOnceItListens() {
    proxyListensOn(SpectatorUtils.SPECTATOR_CHANNEL);

    assertEquals(List.of(new Sent(player.getUniqueId().toString(), false)), player.sent);
  }

  @Test
  void otherChannelsSendNothing() {
    player
        .getPersistentDataContainer()
        .set(SpectatorModule.SPECTATOR_TOGGLE_KEY, PersistentDataType.BOOLEAN, true);

    proxyListensOn("icecream:status");

    assertEquals(List.of(), player.sent);
  }
}
