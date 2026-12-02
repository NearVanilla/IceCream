package com.nearvanilla.iceCream.modules.sit.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import com.nearvanilla.iceCream.modules.sit.SitConfig;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import com.nearvanilla.iceCream.modules.sit.SitTestSupport;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mannequin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SitCommandTest {
  private static final SitConfig CONFIG = new SitConfig(true, Set.of(Material.OAK_STAIRS));

  private SitTestSupport support;
  private PoseManager manager;
  private SitStore store;
  private PlayerMock alex;

  @BeforeEach
  void setUp() {
    support = new SitTestSupport();
    manager = support.manager;
    store = support.store;
    alex = support.player("Alex");
    support.blocks.place(0, 99, 0, Material.STONE);
    alex.teleport(new Location(support.world, 0.5, 100, 0.5));
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private SitCommand command(SitConfig config) {
    return new SitCommand(config, store, manager, support.blocks.shapes);
  }

  private static CommandSourceStack source(CommandSender sender) {
    CommandSourceStack source = mock(CommandSourceStack.class);
    when(source.getSender()).thenReturn(sender);
    return source;
  }

  @Test
  void sitSitsThePlayerDownWhereTheyStand() {
    command(CONFIG).sit(source(alex));

    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
    assertEquals(100.0, alex.getVehicle().getLocation().getY(), 1.0E-9);
  }

  @Test
  void sitAgainStandsThePlayerUp() {
    command(CONFIG).sit(source(alex));

    command(CONFIG).sit(source(alex));

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void sitOnACarpetSitsOnTheCarpet() {
    support.blocks.place(0, 100, 0, Material.WHITE_CARPET);
    alex.teleport(new Location(support.world, 0.5, 100.0625, 0.5));

    command(CONFIG).sit(source(alex));

    assertEquals(100.0625, alex.getVehicle().getLocation().getY(), 1.0E-9);
  }

  @Test
  void sitInTheAirIsRefused() {
    alex.teleport(new Location(support.world, 0.5, 105, 0.5));

    command(CONFIG).sit(source(alex));

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertEquals("You need to be standing on a block.", support.plain(alex.nextComponentMessage()));
  }

  @Test
  void sitWithNoRoomIsRefused() {
    support.blocks.place(0, 100, 0, Material.STONE);
    alex.teleport(new Location(support.world, 0.5, 101, 0.5));
    support.blocks.place(0, 101, 0, Material.STONE);

    command(CONFIG).sit(source(alex));

    assertEquals("There is not enough room there.", support.plain(alex.nextComponentMessage()));
  }

  @Test
  void layLaysThePlayerDown() {
    command(CONFIG).lay(source(alex));

    assertEquals(Optional.of(Kind.LAY), manager.poseOf(alex));
    assertEquals(1, support.world.getEntitiesByClass(Mannequin.class).size());
  }

  @Test
  void sitWhileLyingSitsUp() {
    command(CONFIG).lay(source(alex));

    command(CONFIG).sit(source(alex));

    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
    assertTrue(support.world.getEntitiesByClass(Mannequin.class).isEmpty());
  }

  @Test
  void crawlTogglesCrawling() {
    command(CONFIG).crawl(source(alex));
    assertEquals(Optional.of(Kind.CRAWL), manager.poseOf(alex));

    command(CONFIG).crawl(source(alex));

    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void crawlWhileSittingStandsUpAndCrawls() {
    command(CONFIG).sit(source(alex));

    command(CONFIG).crawl(source(alex));

    assertFalse(alex.isInsideVehicle());
    assertEquals(Optional.of(Kind.CRAWL), manager.poseOf(alex));
  }

  @Test
  void toggleTurnsClickToSitOffAndOn() {
    command(CONFIG).toggle(source(alex));
    assertTrue(store.isClickDisabled(alex));

    command(CONFIG).toggle(source(alex));

    assertFalse(store.isClickDisabled(alex));
  }

  @Test
  void toggleExplainsWhenClickToSitIsOffServerWide() {
    command(new SitConfig(false, Set.of())).toggle(source(alex));

    assertFalse(store.isClickDisabled(alex));
    assertEquals(
        "Click to sit is turned off on this server. You can still use /sit.",
        support.plain(alex.nextComponentMessage()));
  }

  @Test
  void theConsoleCannotSit() {
    ConsoleCommandSenderMock console = support.server.getConsoleSender();

    command(CONFIG).sit(source(console));

    assertEquals(
        "This command can only be used by players.", support.plain(console.nextComponentMessage()));
  }
}
