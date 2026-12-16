package com.nearvanilla.iceCream.modules.villagerOptimisation.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.TestVillagers;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;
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
  private final FreezeStore store = new FreezeStore("icecream");
  private final VillagerOptimisationModule module = mock(VillagerOptimisationModule.class);
  private Logger previousLogger;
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
    previousLogger = IceCream.logger;
    IceCream.logger = Logger.getLogger("VillagerOptimisationCommandTest");
    manager = new TestCommandManager();
    new AnnotationParser<>(manager, CommandSourceStack.class)
        .parse(new VillagerOptimisationCommand(TestVillagers.messages(), store, module));
    when(module.saveEnabled(anyBoolean())).thenReturn(true);
  }

  @AfterEach
  void tearDown() {
    IceCream.logger = previousLogger;
    MockBukkit.unmock();
  }

  private void run(CommandSender sender) {
    run(sender, "stats");
  }

  private void run(CommandSender sender, String subcommand) {
    CommandSourceStack source = mock(CommandSourceStack.class);
    when(source.getSender()).thenReturn(sender);
    manager.commandExecutor().executeCommand(source, "villageroptimisation " + subcommand).join();
  }

  private PlayerMock operator() {
    server.addSimpleWorld("world");
    PlayerMock operator = server.addPlayer();
    operator.setOp(true);
    return operator;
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

  @Test
  void disableTurnsTheModuleOffAndSavesIt() {
    player = operator();
    when(module.isEnabled()).thenReturn(true);
    when(module.disable()).thenReturn(7);

    run(player, "disable");

    verify(module).disable();
    verify(module).saveEnabled(false);
    assertEquals("disabled 7", plain(player.nextComponentMessage()));
    assertNull(player.nextComponentMessage());
  }

  @Test
  void disableWhileOffChangesNothing() {
    player = operator();

    run(player, "disable");

    verify(module, never()).disable();
    verify(module, never()).saveEnabled(false);
    assertEquals("already disabled", plain(player.nextComponentMessage()));
  }

  @Test
  void enableTurnsTheModuleOnAndSavesIt() {
    player = operator();
    when(module.enable()).thenReturn(true);

    run(player, "enable");

    verify(module).saveEnabled(true);
    assertEquals("enabled", plain(player.nextComponentMessage()));
    assertNull(player.nextComponentMessage());
  }

  @Test
  void enableWhileOnChangesNothing() {
    player = operator();
    when(module.isEnabled()).thenReturn(true);

    run(player, "enable");

    verify(module, never()).enable();
    assertEquals("already enabled", plain(player.nextComponentMessage()));
  }

  @Test
  void failedEnableIsReportedAndNotSaved() {
    player = operator();

    run(player, "enable");

    verify(module, never()).saveEnabled(true);
    assertEquals("enable failed", plain(player.nextComponentMessage()));
  }

  @Test
  void aFailedSaveIsReported() {
    player = operator();
    when(module.isEnabled()).thenReturn(true);
    when(module.saveEnabled(false)).thenReturn(false);

    run(player, "disable");

    assertEquals("disabled 0", plain(player.nextComponentMessage()));
    assertEquals("not saved", plain(player.nextComponentMessage()));
  }

  @Test
  void disableAndEnableNeedThePermission() {
    server.addSimpleWorld("world");
    player = server.addPlayer();
    when(module.isEnabled()).thenReturn(true);

    for (String subcommand : new String[] {"disable", "enable"}) {
      CompletionException exception =
          assertThrows(CompletionException.class, () -> run(player, subcommand));
      assertInstanceOf(NoPermissionException.class, exception.getCause());
    }
    verify(module, never()).disable();
    verify(module, never()).enable();
  }
}
