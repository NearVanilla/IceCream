package com.nearvanilla.iceCream.modules.sit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class PoseManagerTest {
  private static final double DELTA = 1.0E-9;

  private final SitStore store = new SitStore("icecream");
  private ServerMock server;
  private World world;
  private SitTestBlocks blocks;
  private PoseManager manager;
  private PlayerMock alex;
  private PlayerMock steve;
  private BiPredicate<World, BoundingBox> room = (world, box) -> true;
  private Player skinnedFor;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    world = server.addSimpleWorld("world");
    blocks = new SitTestBlocks(world);
    PluginMock plugin = MockBukkit.createMockPlugin();
    manager =
        new PoseManager(
            plugin,
            store,
            blocks.shapes,
            (w, box) -> room.test(w, box),
            (body, player) -> skinnedFor = player);
    alex = server.addPlayer("Alex");
    steve = server.addPlayer("Steve");
    alex.teleport(new Location(world, 0.5, 100, 2.5));
    steve.teleport(new Location(world, 0.5, 100, -2.5));
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private SeatSurface slabSeat() {
    Block slab = blocks.slab(0, 100, 0, Slab.Type.BOTTOM);
    return SeatSurface.forClicked(slab, blocks.shapes).orElseThrow();
  }

  private List<Entity> poseEntities() {
    return world.getEntities().stream().filter(store::isPoseEntity).toList();
  }

  @Test
  void sittingMountsThePlayerOnAnUnsavedSeat() {
    assertEquals(PoseResult.DONE, manager.sit(alex, slabSeat()));

    BlockDisplay seat = assertInstanceOf(BlockDisplay.class, alex.getVehicle());
    assertFalse(seat.isPersistent());
    assertTrue(store.isPoseEntity(seat));
    assertEquals(100.5 + PoseManager.SIT_OFFSET, seat.getLocation().getY(), DELTA);
    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
  }

  @Test
  void onlyOnePlayerSitsOnABlock() {
    SeatSurface seat = slabSeat();
    manager.sit(alex, seat);

    assertEquals(PoseResult.OCCUPIED, manager.sit(steve, seat));
    assertFalse(steve.isInsideVehicle());
  }

  @Test
  void sittingNeedsRoomAboveTheSeat() {
    SeatSurface seat = slabSeat();
    blocks.place(0, 101, 0, Material.STONE);

    assertEquals(PoseResult.NO_ROOM, manager.sit(alex, seat));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void flyingPlayersCannotSit() {
    alex.setAllowFlight(true);
    alex.setFlying(true);

    assertEquals(PoseResult.BUSY, manager.sit(alex, slabSeat()));
  }

  @Test
  void stairsTurnTheSitterAwayFromTheBack() {
    Block stairs = blocks.stairs(0, 100, 0, Bisected.Half.BOTTOM, BlockFace.SOUTH);

    manager.sit(alex, SeatSurface.forClicked(stairs, blocks.shapes).orElseThrow());

    assertEquals(180f, Math.abs(alex.getLocation().getYaw()));
  }

  @Test
  void standingUpRemovesTheSeatAndPutsThePlayerOnIt() {
    manager.sit(alex, slabSeat());

    assertTrue(manager.stand(alex));

    assertFalse(alex.isInsideVehicle());
    assertTrue(poseEntities().isEmpty());
    assertEquals(100.5, alex.getLocation().getY(), DELTA);
    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertEquals(PoseResult.DONE, manager.sit(steve, slabSeat()));
  }

  @Test
  void standingUpWithoutRoomOnTheSeatUsesTheTopOfTheBlock() {
    manager.sit(alex, slabSeat());
    room = (w, box) -> box.getMinY() >= 101;

    manager.stand(alex);

    assertEquals(101.0, alex.getLocation().getY(), DELTA);
  }

  @Test
  void standingUpWithNoRoomAnywhereGoesBackToWhereThePlayerStood() {
    manager.sit(alex, slabSeat());
    room = (w, box) -> false;

    manager.stand(alex);

    assertEquals(2.5, alex.getLocation().getZ(), DELTA);
    assertEquals(100.0, alex.getLocation().getY(), DELTA);
  }

  @Test
  void standingWhenNotPosedDoesNothing() {
    assertFalse(manager.stand(alex));
  }

  @Test
  void gettingOffTheSeatRemovesItAndStandsThePlayerUpNextTick() {
    manager.sit(alex, slabSeat());
    Entity seat = alex.getVehicle();
    seat.removePassenger(alex);

    manager.dismounted(alex, seat);

    assertTrue(poseEntities().isEmpty());
    assertEquals(Optional.empty(), manager.poseOf(alex));
    server.getScheduler().performOneTick();
    assertEquals(100.5, alex.getLocation().getY(), DELTA);
  }

  @Test
  void gettingOffSomethingElseIsIgnored() {
    manager.sit(alex, slabSeat());

    manager.dismounted(alex, steve);

    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));
  }

  @Test
  void breakingTheSeatBlockStandsThePlayerUp() {
    SeatSurface seat = slabSeat();
    manager.sit(alex, seat);

    manager.blockRemoved(seat.block());

    assertFalse(alex.isInsideVehicle());
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void aChangedSeatBlockIsNoticedOnTheNextCheck() {
    SeatSurface seat = slabSeat();
    manager.sit(alex, seat);
    manager.tick();
    assertEquals(Optional.of(Kind.SIT), manager.poseOf(alex));

    seat.block().setType(Material.AIR);
    manager.tick();

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void aRemovedSeatIsNoticedOnTheNextCheck() {
    manager.sit(alex, slabSeat());

    alex.getVehicle().remove();
    manager.tick();

    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void seatsOfPlayersWhoLeftAreRemovedOnTheNextCheck() {
    manager.sit(alex, slabSeat());

    alex.disconnect();
    manager.tick();

    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void ownerOfFindsTheSeatOwner() {
    manager.sit(alex, slabSeat());

    assertEquals(Optional.of(alex.getUniqueId()), manager.ownerOf(alex.getVehicle()));
    assertEquals(Optional.empty(), manager.ownerOf(steve));
  }

  @Test
  void aSeatGoingAwayStandsItsOwnerUp() {
    manager.sit(alex, slabSeat());

    manager.entityGone(alex.getVehicle());

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertTrue(poseEntities().isEmpty());
  }

  @Test
  void layingShowsAMannequinAndHidesThePlayer() {
    ItemStack helmet = new ItemStack(Material.DIAMOND_HELMET);
    alex.getEquipment().setHelmet(helmet);

    assertEquals(PoseResult.DONE, manager.lay(alex, slabSeat()));

    Mannequin body = world.getEntitiesByClass(Mannequin.class).stream().findFirst().orElseThrow();
    assertFalse(body.isPersistent());
    assertTrue(body.isInvulnerable());
    assertTrue(store.isPoseEntity(body));
    assertEquals(Pose.SLEEPING, body.getPose());
    assertTrue(body.hasFixedPose());
    assertTrue(body.isImmovable());
    assertNull(body.getDescription());
    assertEquals(helmet, body.getEquipment().getItem(EquipmentSlot.HEAD));
    assertEquals(helmet, alex.getEquipment().getHelmet());
    assertTrue(alex.isInvisible());
    assertEquals(alex, skinnedFor);
    assertEquals(Optional.of(Kind.LAY), manager.poseOf(alex));
    assertEquals(100.5 + PoseManager.LAY_OFFSET, alex.getVehicle().getLocation().getY(), DELTA);
  }

  @Test
  void gettingUpFromLayingRemovesTheMannequinAndShowsThePlayer() {
    alex.getEquipment().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
    manager.lay(alex, slabSeat());

    manager.stand(alex);

    assertTrue(world.getEntitiesByClass(Mannequin.class).isEmpty());
    assertTrue(poseEntities().isEmpty());
    assertFalse(alex.isInvisible());
    assertEquals(Material.DIAMOND_HELMET, alex.getEquipment().getHelmet().getType());
  }

  @Test
  void aPlayerWhoWasInvisibleStaysInvisibleAfterGettingUp() {
    alex.setInvisible(true);
    manager.lay(alex, slabSeat());

    manager.stand(alex);

    assertTrue(alex.isInvisible());
  }

  @Test
  void aKilledMannequinIsNoticedOnTheNextCheck() {
    manager.lay(alex, slabSeat());
    Mannequin body = world.getEntitiesByClass(Mannequin.class).iterator().next();

    body.remove();
    manager.tick();

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertFalse(alex.isInvisible());
  }

  @Test
  void theMannequinPointsItsHeadAwayFromWhereThePlayerLooks() {
    // Looking south (yaw 0), the head points north (yaw 180), so the feet, where the mannequin
    // stands, are south of the seat.
    alex.setRotation(0, 0);

    manager.lay(alex, slabSeat());

    Mannequin body = world.getEntitiesByClass(Mannequin.class).iterator().next();
    assertEquals(0.5, body.getLocation().getX(), 1.0E-6);
    assertEquals(0.5 + LayBody.BODY_LENGTH, body.getLocation().getZ(), 1.0E-6);
    assertEquals(100.5 + LayBody.BODY_OFFSET, body.getLocation().getY(), DELTA);
    assertEquals(-90f, body.getLocation().getYaw(), 1.0E-4);
  }

  @Test
  void bodyYawPointsTheHeadAlongTheGivenYaw() {
    // Head west (yaw 90) needs body yaw 0; head south (yaw 0) needs body yaw 90.
    assertEquals(0f, LayBody.bodyYawForHead(90));
    assertEquals(90f, LayBody.bodyYawForHead(0));
    assertEquals(-90f, LayBody.bodyYawForHead(180));
    assertEquals(180f, LayBody.bodyYawForHead(-90));
  }

  @Test
  void crawlingFixesTheSwimmingPoseAndShowsABarrierAboveTheHead() {
    blocks.place(0, 99, 2, Material.STONE);

    assertEquals(PoseResult.DONE, manager.crawl(alex));

    assertEquals(Pose.SWIMMING, alex.getPose());
    assertTrue(alex.hasFixedPose());
    assertEquals(Optional.of(Kind.CRAWL), manager.poseOf(alex));
  }

  @Test
  void stoppingCrawlingUnfixesThePose() {
    manager.crawl(alex);

    assertTrue(manager.stand(alex));

    assertFalse(alex.hasFixedPose());
    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void crawlersWhoStartFlyingStopCrawling() {
    manager.crawl(alex);
    alex.setAllowFlight(true);
    alex.setFlying(true);

    manager.tick();

    assertEquals(Optional.empty(), manager.poseOf(alex));
  }

  @Test
  void standAllStandsEveryoneUp() {
    manager.sit(alex, slabSeat());
    manager.crawl(steve);

    manager.standAll();

    assertEquals(Optional.empty(), manager.poseOf(alex));
    assertEquals(Optional.empty(), manager.poseOf(steve));
    assertTrue(poseEntities().isEmpty());
  }
}
