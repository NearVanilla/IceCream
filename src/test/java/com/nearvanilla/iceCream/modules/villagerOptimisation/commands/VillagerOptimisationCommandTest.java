package com.nearvanilla.iceCream.modules.villagerOptimisation.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationConfig;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.concurrent.CompletionException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Villager;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.exception.NoPermissionException;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class VillagerOptimisationCommandTest {
  private static final VillagerOptimisationConfig.Messages MESSAGES =
      new VillagerOptimisationConfig.Messages(
          "frozen", "unfrozen", "<world>: <confined> confined, <nametag> tagged, <total> total");

  private final FreezeStore store = new FreezeStore("icecream");
  private ServerMock server;
  private PlayerMock player;
  private CommandManager<CommandSourceStack> manager;

  /** A command manager that registers nothing with the server, for running commands in tests. */
  private static final class TestCommandManager extends CommandManager<CommandSourceStack> {
    TestCommandManager() {
      super(
          ExecutionCoordinator.simpleCoordinator(),
          CommandRegistrationHandler.nullCommandRegistrationHandler());
    }

    @Override
    public boolean hasPermission(CommandSourceStack sender, String permission) {
      return permission.isEmpty() || sender.getSender().hasPermission(permission);
    }
  }

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    manager = new TestCommandManager();
    new AnnotationParser<>(manager, CommandSourceStack.class)
        .parse(new VillagerOptimisationCommand(MESSAGES, store));
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private void run(CommandSender sender) {
    CommandSourceStack source = mock(CommandSourceStack.class);
    when(source.getSender()).thenReturn(sender);
    manager.commandExecutor().executeCommand(source, "villageroptimisation stats").join();
  }

  private static Villager spawn(World world) {
    return world.spawn(new Location(world, 0.5, 64, 0.5), Villager.class);
  }

  private static String plain(Component component) {
    return PlainTextComponentSerializer.plainText().serialize(component);
  }

  @Test
  void countsFrozenVillagersPerWorld() {
    World overworld = server.addSimpleWorld("world");
    World other = server.addSimpleWorld("other");
    store.setReason(spawn(overworld), FreezeReason.CONFINED);
    store.setReason(spawn(overworld), FreezeReason.CONFINED);
    store.setReason(spawn(overworld), FreezeReason.NAME_TAG);
    spawn(overworld);
    spawn(other);
    player = server.addPlayer();
    player.setOp(true);

    run(player);

    assertEquals("world: 2 confined, 1 tagged, 4 total", plain(player.nextComponentMessage()));
    assertEquals("other: 0 confined, 0 tagged, 1 total", plain(player.nextComponentMessage()));
    assertNull(player.nextComponentMessage());
  }

  @Test
  void needsThePermission() {
    server.addSimpleWorld("world");
    player = server.addPlayer();

    CompletionException exception = assertThrows(CompletionException.class, () -> run(player));

    assertInstanceOf(NoPermissionException.class, exception.getCause());
  }

  @Test
  void operatorsHaveThePermission() {
    server.addSimpleWorld("world");
    player = server.addPlayer();
    player.setOp(true);

    run(player);

    assertEquals("world: 0 confined, 0 tagged, 0 total", plain(player.nextComponentMessage()));
  }
}
