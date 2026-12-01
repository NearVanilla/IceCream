package com.nearvanilla.iceCream.modules.sit.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import com.nearvanilla.iceCream.modules.sit.SitConfig;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import com.nearvanilla.iceCream.modules.sit.SitTestSupport;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ClickToSitListenerTest {
  private static final SitConfig CONFIG =
      new SitConfig(
          true, Set.of(Material.OAK_STAIRS, Material.OAK_SLAB, Material.SNOW, Material.STONE));

  private SitTestSupport support;
  private PoseManager manager;
  private SitStore store;
  private PlayerMock alex;

  @BeforeEach
  void setUp() {
    support = new SitTestSupport();
    manager = support.manager;
    store = support.store;
    alex = support.player("Alex", ClickToSitListener.PERMISSION);
    alex.teleport(new Location(support.world, 0.5, 100, 2.5));
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private ClickToSitListener listener(SitConfig config) {
    return new ClickToSitListener(config, store, manager, support.blocks.shapes);
  }

  private PlayerInteractEvent click(Block block) {
    return new PlayerInteractEvent(
        alex,
        Action.RIGHT_CLICK_BLOCK,
        alex.getInventory().getItemInMainHand(),
        block,
        BlockFace.UP,
        EquipmentSlot.HAND);
  }

  private Block stairs() {
    return support.blocks.stairs(0, 100, 0, Bisected.Half.BOTTOM, BlockFace.NORTH);
  }

  @Test
  void clickingStairsWithAnEmptyHandSitsThePlayerDown() {
    PlayerInteractEvent event = click(stairs());

    listener(CONFIG).onInteract(event);

    assertInstanceOf(BlockDisplay.class, alex.getVehicle());
    assertEquals(Event.Result.DENY, event.useInteractedBlock());
    assertEquals(Event.Result.DENY, event.useItemInHand());
  }

  @Test
  void clickingASingleSnowLayerSitsOnTheBlockBelow() {
    support.blocks.place(0, 99, 0, Material.STONE);
    Block snow = support.blocks.snow(0, 100, 0, 1);

    listener(CONFIG).onInteract(click(snow));

    assertEquals(100.0, alex.getVehicle().getLocation().getY(), 1.0E-9);
  }

  @Test
  void clickingWithAnItemDoesNothing() {
    alex.getInventory().setItemInMainHand(new ItemStack(Material.STICK));

    listener(CONFIG).onInteract(click(stairs()));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void clickingWithABlockInTheOffHandDoesNothing() {
    alex.getInventory().setItemInOffHand(new ItemStack(Material.TORCH));

    listener(CONFIG).onInteract(click(stairs()));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void clickingWithAShieldInTheOffHandSits() {
    alex.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));

    listener(CONFIG).onInteract(click(stairs()));

    assertInstanceOf(BlockDisplay.class, alex.getVehicle());
  }

  @Test
  void sneakingDoesNothing() {
    alex.setSneaking(true);

    listener(CONFIG).onInteract(click(stairs()));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void playersWithoutThePermissionDoNotSit() {
    PlayerMock steve = support.server.addPlayer("Steve");
    PlayerInteractEvent event =
        new PlayerInteractEvent(
            steve,
            Action.RIGHT_CLICK_BLOCK,
            ItemStack.empty(),
            stairs(),
            BlockFace.UP,
            EquipmentSlot.HAND);

    listener(CONFIG).onInteract(event);

    assertFalse(steve.isInsideVehicle());
  }

  @Test
  void playersWhoTurnedItOffDoNotSit() {
    store.setClickDisabled(alex, true);

    listener(CONFIG).onInteract(click(stairs()));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void nobodySitsWhenItIsTurnedOffInTheConfig() {
    listener(new SitConfig(false, CONFIG.sittableBlocks())).onInteract(click(stairs()));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void blocksNotInTheListAreNotSeats() {
    Block slab = support.blocks.slab(0, 100, 0, Slab.Type.BOTTOM);

    listener(new SitConfig(true, Set.of(Material.OAK_STAIRS))).onInteract(click(slab));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void topSlabsAreNotSeats() {
    listener(CONFIG).onInteract(click(support.blocks.slab(0, 100, 0, Slab.Type.TOP)));

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void clicksAnotherPluginDeniedAreIgnored() {
    PlayerInteractEvent event = click(stairs());
    event.setUseInteractedBlock(Event.Result.DENY);

    listener(CONFIG).onInteract(event);

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void offHandClicksAreIgnored() {
    PlayerInteractEvent event =
        new PlayerInteractEvent(
            alex,
            Action.RIGHT_CLICK_BLOCK,
            ItemStack.empty(),
            stairs(),
            BlockFace.UP,
            EquipmentSlot.OFF_HAND);

    listener(CONFIG).onInteract(event);

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void leftClicksAreIgnored() {
    PlayerInteractEvent event =
        new PlayerInteractEvent(
            alex,
            Action.LEFT_CLICK_BLOCK,
            ItemStack.empty(),
            stairs(),
            BlockFace.UP,
            EquipmentSlot.HAND);

    listener(CONFIG).onInteract(event);

    assertFalse(alex.isInsideVehicle());
  }

  @Test
  void anOccupiedSeatTellsThePlayer() {
    Block stairs = stairs();
    PlayerMock steve = support.player("Steve", ClickToSitListener.PERMISSION);
    steve.teleport(new Location(support.world, 0.5, 100, -2.5));
    listener(CONFIG)
        .onInteract(
            new PlayerInteractEvent(
                steve,
                Action.RIGHT_CLICK_BLOCK,
                ItemStack.empty(),
                stairs,
                BlockFace.UP,
                EquipmentSlot.HAND));

    PlayerInteractEvent event = click(stairs);
    listener(CONFIG).onInteract(event);

    assertFalse(alex.isInsideVehicle());
    assertEquals(Event.Result.ALLOW, event.useInteractedBlock());
    assertEquals("Someone is already there.", support.plain(alex.nextComponentMessage()));
  }

  @Test
  void clickingWhileCrawlingDoesNothing() {
    manager.crawl(alex);

    listener(CONFIG).onInteract(click(stairs()));

    assertEquals(Optional.of(Kind.CRAWL), manager.poseOf(alex));
    assertNull(alex.getVehicle());
  }
}
