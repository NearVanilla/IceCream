package com.nearvanilla.iceCream.modules.howMany.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.howMany.HowManyConfig;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import java.util.concurrent.CompletionException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.exception.ArgumentParseException;
import org.incendo.cloud.exception.NoPermissionException;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.incendo.cloud.suggestion.Suggestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class HowManyCommandTest {
  private static final HowManyConfig CONFIG =
      new HowManyConfig(
          20,
          50,
          new HowManyConfig.Messages(
              "<entity> within <distance>: <count>", "at most <max> blocks"));

  private ServerMock server;
  private Plugin plugin;
  private World world;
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
    plugin = MockBukkit.createMockPlugin();
    world = server.addSimpleWorld("world");
    player = server.addPlayer();
    player.teleport(new Location(world, 0.5, 64, 0.5));
    manager = new TestCommandManager();
    HowManyCommand.registerParsers(manager);
    new AnnotationParser<>(manager, CommandSourceStack.class).parse(new HowManyCommand(CONFIG));
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private static CommandSourceStack source(CommandSender sender) {
    CommandSourceStack source = mock(CommandSourceStack.class);
    when(source.getSender()).thenReturn(sender);
    return source;
  }

  private void run(CommandSender sender, String input) {
    manager.commandExecutor().executeCommand(source(sender), input).join();
  }

  private Throwable fail(CommandSender sender, String input) {
    CompletionException exception =
        assertThrows(CompletionException.class, () -> run(sender, input));
    return exception.getCause();
  }

  private void grant(String... permissions) {
    for (String permission : permissions) {
      player.addAttachment(plugin, permission, true);
    }
  }

  private void spawnCows(int count, double distance) {
    for (int i = 0; i < count; i++) {
      world.spawnEntity(new Location(world, 0.5 + distance, 64, 0.5), EntityType.COW);
    }
  }

  private static String plain(Component component) {
    return PlainTextComponentSerializer.plainText().serialize(component);
  }

  @Test
  void countsWithinTheDefaultDistance() {
    grant(HowManyCommand.USE_PERMISSION);
    spawnCows(3, 5);
    spawnCows(2, 30);

    run(player, "howmany cow");

    Component message = player.nextComponentMessage();
    assertEquals("Cow within 20: 3", plain(message));
  }

  @Test
  void showsTheEntityNameInThePlayersLanguage() {
    grant(HowManyCommand.USE_PERMISSION);

    run(player, "howmany cow");

    Component entity = player.nextComponentMessage().children().getFirst();
    assertInstanceOf(TranslatableComponent.class, entity);
    assertEquals("entity.minecraft.cow", ((TranslatableComponent) entity).key());
  }

  @Test
  void acceptsTheMinecraftNamespace() {
    grant(HowManyCommand.USE_PERMISSION);
    spawnCows(1, 1);

    run(player, "howmany minecraft:cow");

    assertEquals("Cow within 20: 1", plain(player.nextComponentMessage()));
  }

  @Test
  void countsWithinTheGivenDistance() {
    grant(HowManyCommand.USE_PERMISSION, HowManyCommand.DISTANCE_PERMISSION);
    spawnCows(3, 5);
    spawnCows(2, 30);

    run(player, "howmany cow 40");
    assertEquals("Cow within 40: 5", plain(player.nextComponentMessage()));

    run(player, "howmany cow 2.5");
    assertEquals("Cow within 2.5: 0", plain(player.nextComponentMessage()));
  }

  @Test
  void refusesDistancesOverTheMaximum() {
    grant(HowManyCommand.USE_PERMISSION, HowManyCommand.DISTANCE_PERMISSION);

    run(player, "howmany cow 50.5");

    assertEquals("at most 50 blocks", plain(player.nextComponentMessage()));
    assertNull(player.nextComponentMessage());
  }

  @Test
  void refusesNegativeDistances() {
    grant(HowManyCommand.USE_PERMISSION, HowManyCommand.DISTANCE_PERMISSION);

    assertInstanceOf(ArgumentParseException.class, fail(player, "howmany cow -1"));
  }

  @Test
  void refusesUnknownEntities() {
    grant(HowManyCommand.USE_PERMISSION);

    assertInstanceOf(ArgumentParseException.class, fail(player, "howmany notamob"));
  }

  @Test
  void needsTheUsePermission() {
    assertInstanceOf(NoPermissionException.class, fail(player, "howmany cow"));
  }

  @Test
  void distanceNeedsTheDistancePermission() {
    grant(HowManyCommand.USE_PERMISSION);

    assertInstanceOf(NoPermissionException.class, fail(player, "howmany cow 10"));
  }

  @Test
  void distanceAloneIsNotEnough() {
    grant(HowManyCommand.DISTANCE_PERMISSION);

    assertInstanceOf(NoPermissionException.class, fail(player, "howmany cow 10"));
  }

  @Test
  void needsAPlayer() {
    ConsoleCommandSenderMock console = server.getConsoleSender();

    run(console, "howmany cow");

    assertEquals(
        "This command can only be used by players.", plain(console.nextComponentMessage()));
  }

  @Test
  void suggestsEntityTypes() {
    grant(HowManyCommand.USE_PERMISSION);

    List<String> suggestions =
        manager.suggestionFactory().suggestImmediately(source(player), "howmany co").list().stream()
            .map(Suggestion::suggestion)
            .toList();

    assertTrue(suggestions.contains("cow"), suggestions.toString());
    assertTrue(suggestions.contains("minecraft:cow"), suggestions.toString());
  }
}
