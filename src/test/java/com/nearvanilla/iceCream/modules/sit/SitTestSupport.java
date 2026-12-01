package com.nearvanilla.iceCream.modules.sit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.World;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

/**
 * A mocked server with a world and a pose manager for sit tests. Room to stand is always free, and
 * mannequins are not given skins, which MockBukkit cannot do. Call {@link MockBukkit#unmock()}
 * after each test.
 */
public final class SitTestSupport {
  public final ServerMock server;
  public final World world;
  public final PluginMock plugin;
  public final SitTestBlocks blocks;
  public final SitStore store = new SitStore("icecream");
  public final PoseManager manager;

  public SitTestSupport() {
    server = MockBukkit.mock();
    world = server.addSimpleWorld("world");
    plugin = MockBukkit.createMockPlugin();
    blocks = new SitTestBlocks(world);
    manager = new PoseManager(plugin, store, blocks.shapes, (w, box) -> true, (body, p) -> {});
  }

  /**
   * Adds a player with some permissions.
   *
   * @param name the player's name
   * @param permissions the permissions to give them
   * @return the player
   */
  public PlayerMock player(String name, String... permissions) {
    PlayerMock player = server.addPlayer(name);
    for (String permission : permissions) player.addAttachment(plugin, permission, true);
    return player;
  }

  /**
   * Gets a message's plain text.
   *
   * @param message the message
   * @return the text, or null for no message
   */
  public String plain(Component message) {
    return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
  }
}
