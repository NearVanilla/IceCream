package com.nearvanilla.iceCream.modules.sit.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import com.nearvanilla.iceCream.modules.sit.SeatSurface;
import com.nearvanilla.iceCream.modules.sit.SitTestSupport;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PoseListenerTest {
  private SitTestSupport support;
  private PoseManager manager;
  private PoseListener listener;
  private PlayerMock alex;
  private Block slab;

  @BeforeEach
  void setUp() {
    support = new SitTestSupport();
    manager = support.manager;
    listener = new PoseListener(support.plugin, manager);
    alex = support.player("Alex");
    alex.teleport(new Location(support.world, 0.5, 100, 2.5));
    slab = support.blocks.slab(0, 100, 0, Slab.Type.BOTTOM);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private void sit() {
    manager.sit(alex, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
  }

  private List<Entity> poseEntities() {
    return support.world.getEntities().stream().filter(support.store::isPoseEntity).toList();
  }

  @Test
  void gettingOffTheSeatRemovesIt() {
    sit();
    Entity seat = alex.getVehicle();
    seat.removePassenger(alex);

    listener.onDismount(new EntityDismountEvent(alex, seat));

    assertTrue(poseEntities().isEmpty());
    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void leavingStandsThePlayerUpOnTheSeat() {
    sit();

    listener.onQuit(
        new PlayerQuitEvent(alex, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));

    assertFalse(alex.isInsideVehicle());
    assertTrue(poseEntities().isEmpty());
    assertEquals(100.5, alex.getLocation().getY(), 1.0E-9);
  }

  @Test
  void dyingStandsThePlayerUp() {
    sit();

    PlayerDeathEvent death = mock(PlayerDeathEvent.class);
    when(death.getEntity()).thenReturn(alex);

    listener.onDeath(death);

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void teleportingStandsThePlayerUpWithoutMovingThemBack() {
    sit();
    Location far = new Location(support.world, 50, 100, 50);

    listener.onTeleport(new PlayerTeleportEvent(alex, alex.getLocation(), far));

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void sneakingStopsCrawling() {
    manager.crawl(alex);

    listener.onSneak(new PlayerToggleSneakEvent(alex, true));

    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void sneakingDoesNotStandUpASitter() {
    sit();

    listener.onSneak(new PlayerToggleSneakEvent(alex, true));

    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
  }

  @Test
  void breakingTheSeatBlockStandsThePlayerUp() {
    sit();

    listener.onBlockBreak(new BlockBreakEvent(slab, support.player("Steve")));

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void breakingAnotherBlockLeavesThePlayerSitting() {
    sit();
    Block other = support.blocks.place(5, 100, 5, Material.STONE);

    listener.onBlockBreak(new BlockBreakEvent(other, support.player("Steve")));

    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
  }

  @Test
  void aLyingPlayersNewArmorGoesOnTheMannequin() {
    manager.lay(alex, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
    ItemStack helmet = new ItemStack(Material.IRON_HELMET);
    alex.getEquipment().setHelmet(helmet);

    listener.onEquipmentChange(new EntityEquipmentChangedEvent(alex, Map.of()));
    support.server.getScheduler().performOneTick();

    Mannequin body = support.world.getEntitiesByClass(Mannequin.class).iterator().next();
    assertEquals(helmet, body.getEquipment().getItem(EquipmentSlot.HEAD));
  }

  private static final Map<EquipmentSlot, ItemStack> EMPTY_HANDS =
      Map.of(EquipmentSlot.HAND, ItemStack.empty(), EquipmentSlot.OFF_HAND, ItemStack.empty());

  private void lay(Player player) {
    manager.lay(player, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
  }

  private Mannequin body() {
    return support.world.getEntitiesByClass(Mannequin.class).iterator().next();
  }

  /** Makes a player who is the same as Alex to the module, to see what they are sent. */
  private Player alexViewer() {
    Player viewer = mock(Player.class);
    when(viewer.getUniqueId()).thenReturn(alex.getUniqueId());
    when(viewer.isOnline()).thenReturn(true);
    return viewer;
  }

  @Test
  void aLyingPlayerSeesTheirMannequinWithEmptyHandsOnceTheySeeIt() {
    alex.getEquipment().setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
    alex.getEquipment().setItemInOffHand(new ItemStack(Material.SHIELD));
    lay(alex);
    Mannequin body = body();
    Player viewer = alexViewer();

    listener.onTrack(new PlayerTrackEntityEvent(viewer, body));
    verify(viewer, never()).sendEquipmentChange(any(LivingEntity.class), anyMap());
    support.server.getScheduler().performOneTick();

    verify(viewer).sendEquipmentChange(body, EMPTY_HANDS);
    assertEquals(Material.DIAMOND_SWORD, body.getEquipment().getItemInMainHand().getType());
    assertEquals(Material.SHIELD, body.getEquipment().getItemInOffHand().getType());
    assertEquals(Material.DIAMOND_SWORD, alex.getInventory().getItemInMainHand().getType());
    assertEquals(Material.SHIELD, alex.getInventory().getItemInOffHand().getType());
  }

  @Test
  void anotherPlayerStillSeesTheMannequinHoldingItems() {
    lay(alex);
    Mannequin body = body();
    Player other = mock(Player.class);
    when(other.getUniqueId()).thenReturn(support.player("Bob").getUniqueId());
    when(other.isOnline()).thenReturn(true);

    listener.onTrack(new PlayerTrackEntityEvent(other, body));
    support.server.getScheduler().performOneTick();

    verify(other, never()).sendEquipmentChange(any(LivingEntity.class), anyMap());
  }

  @Test
  void aPlayerWhoStoodUpIsNotSentEmptyHands() {
    lay(alex);
    Mannequin body = body();
    Player viewer = alexViewer();

    listener.onTrack(new PlayerTrackEntityEvent(viewer, body));
    manager.stand(alex);
    support.server.getScheduler().performOneTick();

    verify(viewer, never()).sendEquipmentChange(any(LivingEntity.class), anyMap());
  }

  @Test
  void theMannequinsHandsAreEmptiedForItsPlayerAgainWhenItsEquipmentChanges() {
    PlayerMock steve = spy(new PlayerMock(support.server, "Steve"));
    support.server.addPlayer(steve);
    steve.teleport(new Location(support.world, 0.5, 100, 2.5));
    lay(steve);
    Mannequin body = body();
    steve.getEquipment().setItemInMainHand(new ItemStack(Material.TORCH));

    listener.onEquipmentChange(new EntityEquipmentChangedEvent(steve, Map.of()));
    support.server.getScheduler().performOneTick();
    assertEquals(Material.TORCH, body.getEquipment().getItemInMainHand().getType());
    listener.onEquipmentChange(new EntityEquipmentChangedEvent(body, Map.of()));
    verify(steve, never()).sendEquipmentChange(body, EMPTY_HANDS);
    support.server.getScheduler().performOneTick();

    verify(steve).sendEquipmentChange(body, EMPTY_HANDS);
    assertEquals(Material.TORCH, body.getEquipment().getItemInMainHand().getType());
    assertEquals(Material.TORCH, steve.getInventory().getItemInMainHand().getType());
  }
}
