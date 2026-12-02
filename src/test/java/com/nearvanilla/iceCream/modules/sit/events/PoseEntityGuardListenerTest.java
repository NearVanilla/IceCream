package com.nearvanilla.iceCream.modules.sit.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.SeatSurface;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import com.nearvanilla.iceCream.modules.sit.SitTestSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pig;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PoseEntityGuardListenerTest {
  private SitTestSupport support;
  private SitStore store;
  private PoseManager manager;
  private PoseEntityGuardListener listener;
  private PlayerMock alex;
  private PlayerMock steve;
  private Block slab;

  @BeforeEach
  void setUp() {
    support = new SitTestSupport();
    store = support.store;
    manager = support.manager;
    listener = new PoseEntityGuardListener(store, manager);
    alex = support.player("Alex");
    steve = support.player("Steve");
    alex.teleport(new Location(support.world, 0.5, 100, 2.5));
    slab = support.blocks.slab(0, 100, 0, Slab.Type.BOTTOM);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private Mannequin lay() {
    alex.getEquipment().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
    manager.lay(alex, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
    return support.world.getEntitiesByClass(Mannequin.class).iterator().next();
  }

  private Entity sit() {
    manager.sit(alex, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
    return alex.getVehicle();
  }

  @Test
  void bodiesCannotBeHurt() {
    EntityDamageEvent event = mock(EntityDamageEvent.class);
    when(event.getEntity()).thenReturn(lay());

    listener.onDamage(event);

    verify(event).setCancelled(true);
  }

  @Test
  void otherEntitiesCanBeHurt() {
    EntityDamageEvent event = mock(EntityDamageEvent.class);
    when(event.getEntity()).thenReturn(steve);

    listener.onDamage(event);

    verify(event, org.mockito.Mockito.never()).setCancelled(true);
  }

  @Test
  void bodiesDoNotBurn() {
    EntityCombustEvent event = new EntityCombustEvent(lay(), 5f);

    listener.onCombust(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void aKilledBodyDropsNothingAndItsPlayerGetsUp() {
    Mannequin body = lay();
    List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Material.DIAMOND_HELMET)));
    EntityDeathEvent event = new EntityDeathEvent(body, mock(DamageSource.class), drops, 5);

    listener.onDeath(event);

    assertTrue(event.getDrops().isEmpty());
    assertEquals(0, event.getDroppedExp());
    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertFalse(alex.isInvisible());
  }

  @Test
  void otherDeathsKeepTheirDrops() {
    Pig pig = support.world.spawn(new Location(support.world, 3, 100, 3), Pig.class);
    List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Material.PORKCHOP)));
    EntityDeathEvent event = new EntityDeathEvent(pig, mock(DamageSource.class), drops, 1);

    listener.onDeath(event);

    assertEquals(1, event.getDrops().size());
  }

  @Test
  void bodiesCannotBeClicked() {
    PlayerInteractEntityEvent event = new PlayerInteractEntityEvent(steve, lay());

    listener.onInteract(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void dispensersCannotPutArmorOnBodies() {
    Block dispenser = support.blocks.place(3, 100, 3, Material.DISPENSER);
    BlockDispenseArmorEvent event =
        new BlockDispenseArmorEvent(dispenser, new ItemStack(Material.IRON_HELMET), lay());

    listener.onDispenseArmor(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void othersCannotRideASeat() {
    EntityMountEvent event = new EntityMountEvent(steve, sit());

    listener.onMount(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theOwnerCanRideTheirSeat() {
    EntityMountEvent event = new EntityMountEvent(alex, sit());

    listener.onMount(event);

    assertFalse(event.isCancelled());
  }

  @Test
  void unloadingASeatRemovesItAndStandsThePlayerUp() {
    Entity seat = sit();

    listener.onEntitiesUnload(new EntitiesUnloadEvent(seat.getChunk(), List.of(seat)));

    assertFalse(seat.isValid());
    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void leftoverSeatsAreRemovedWhenTheyLoad() {
    Pig leftover = support.world.spawn(new Location(support.world, 3, 100, 3), Pig.class);
    store.markPoseEntity(leftover);
    Entity seat = sit();

    listener.onEntitiesLoad(new EntitiesLoadEvent(seat.getChunk(), List.of(leftover, seat)));

    assertFalse(leftover.isValid());
    assertTrue(seat.isValid());
  }
}
