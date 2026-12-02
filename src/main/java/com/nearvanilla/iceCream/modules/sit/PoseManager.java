package com.nearvanilla.iceCream.modules.sit;

import com.nearvanilla.iceCream.modules.sit.SeatSurface.BlockShapes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * Sits players down, lays them down and makes them crawl, and stands them back up.
 *
 * <p>Sitting and lying use an invisible {@link BlockDisplay} as the seat. Display entities hold no
 * items, have no hitbox and cannot be clicked, so nothing can be put on, taken from or dropped by a
 * seat. Seats are never saved with the world. Lying also hides the player and shows a {@link
 * Mannequin} with their skin lying in their place, see {@link LayBody}. Crawling fixes the player's
 * pose to swimming on the server and shows them a barrier above their head that only they can see,
 * so their own game crawls too.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class PoseManager {
  /** How far above the surface a sitting player's seat entity goes. */
  static final double SIT_OFFSET = 0.0;

  /** How far below the surface a lying player's seat goes, so their eyes are near the floor. */
  static final double LAY_OFFSET = -0.72;

  private static final double PLAYER_WIDTH = 0.6;
  private static final double PLAYER_HEIGHT = 1.8;
  private static final double CRAWL_HEIGHT = 0.6;

  /** Checks whether a box in a world is free of blocks a player would collide with. */
  public static final BiPredicate<World, BoundingBox> SERVER_ROOM =
      (world, box) -> !world.hasCollisionsIn(box);

  /** What a player is doing. */
  public enum Kind {
    SIT,
    LAY,
    CRAWL
  }

  /** A player sitting or lying on a seat. */
  private record Seated(
      Kind kind,
      SeatSurface surface,
      Material blockType,
      double blockTop,
      BlockDisplay seat,
      @Nullable LayBody body,
      Location returnTo) {}

  private final Plugin plugin;
  private final SitStore store;
  private final BlockShapes shapes;
  private final BiPredicate<World, BoundingBox> isRoomFree;
  private final BiConsumer<Mannequin, Player> skin;
  private final Map<UUID, Seated> seated = new HashMap<>();
  private final Map<Block, UUID> occupied = new HashMap<>();
  private final Map<UUID, @Nullable Location> crawling = new HashMap<>();

  /**
   * Creates the manager.
   *
   * @param plugin the plugin, for scheduling and hiding equipment
   * @param store marks the entities the module spawns
   * @param shapes reads block collision shapes
   * @param isRoomFree checks that a box has no blocks a player would collide with, normally {@link
   *     #SERVER_ROOM}
   * @param skin gives a lying player's mannequin their skin, normally {@link LayBody#COPY_SKIN}
   */
  public PoseManager(
      Plugin plugin,
      SitStore store,
      BlockShapes shapes,
      BiPredicate<World, BoundingBox> isRoomFree,
      BiConsumer<Mannequin, Player> skin) {
    this.plugin = plugin;
    this.store = store;
    this.shapes = shapes;
    this.isRoomFree = isRoomFree;
    this.skin = skin;
  }

  /**
   * Gets what a player is doing.
   *
   * @param player the player
   * @return the pose, or empty if the player is standing normally
   */
  public Optional<Kind> poseOf(Player player) {
    Seated seat = seated.get(player.getUniqueId());
    if (seat != null) return Optional.of(seat.kind());
    return crawling.containsKey(player.getUniqueId()) ? Optional.of(Kind.CRAWL) : Optional.empty();
  }

  /**
   * Sits a player down on a seat.
   *
   * @param player the player
   * @param surface where to sit
   * @return the outcome
   */
  public PoseResult sit(Player player, SeatSurface surface) {
    return seat(player, surface, Kind.SIT);
  }

  /**
   * Lays a player down on a seat.
   *
   * @param player the player
   * @param surface where to lie
   * @return the outcome
   */
  public PoseResult lay(Player player, SeatSurface surface) {
    return seat(player, surface, Kind.LAY);
  }

  private PoseResult seat(Player player, SeatSurface surface, Kind kind) {
    if (isBusy(player)) return PoseResult.BUSY;
    if (occupied.containsKey(surface.block())) return PoseResult.OCCUPIED;
    double headroom = kind == Kind.LAY ? SeatSurface.LAY_HEADROOM : SeatSurface.SIT_HEADROOM;
    if (!surface.hasRoom(headroom, shapes)) return PoseResult.NO_ROOM;

    Location returnTo = player.getLocation();
    Location seatLocation = surface.seatLocation(kind == Kind.LAY ? LAY_OFFSET : SIT_OFFSET);
    BlockDisplay seat =
        surface
            .block()
            .getWorld()
            .spawn(
                seatLocation,
                BlockDisplay.class,
                display -> {
                  display.setPersistent(false);
                  display.setInvulnerable(true);
                  display.setSilent(true);
                  store.markPoseEntity(display);
                });
    if (!seat.addPassenger(player)) {
      seat.remove();
      return PoseResult.BUSY;
    }
    if (surface.yaw() != null) player.setRotation(surface.yaw(), player.getLocation().getPitch());

    LayBody body = null;
    if (kind == Kind.LAY) {
      try {
        body = LayBody.spawn(store, skin, player, surface);
      } catch (RuntimeException exception) {
        seat.removePassenger(player);
        seat.remove();
        throw exception;
      }
    }
    Block block = surface.block();
    seated.put(
        player.getUniqueId(),
        new Seated(
            kind, surface, block.getType(), shapes.collisionTop(block), seat, body, returnTo));
    occupied.put(block, player.getUniqueId());
    return PoseResult.DONE;
  }

  /**
   * Makes a player crawl.
   *
   * @param player the player
   * @return the outcome
   */
  public PoseResult crawl(Player player) {
    if (isBusy(player)) return PoseResult.BUSY;
    player.setPose(Pose.SWIMMING, true);
    crawling.put(player.getUniqueId(), null);
    updateCrawl(player, player.getLocation());
    return PoseResult.DONE;
  }

  /**
   * Moves a crawling player's barrier above their head as they move.
   *
   * @param player the player
   * @param to where the player is now
   */
  public void updateCrawl(Player player, Location to) {
    if (!crawling.containsKey(player.getUniqueId())) return;
    Location current = crawling.get(player.getUniqueId());
    Block target =
        to.getWorld()
            .getBlockAt(
                to.getBlockX(), (int) Math.floor(to.getY() + CRAWL_HEIGHT) + 1, to.getBlockZ());
    Location wanted = canHoldBarrier(target) ? target.getLocation() : null;
    if (wanted != null && wanted.equals(current)) return;
    if (current != null) restoreBlock(player, current);
    if (wanted != null) player.sendBlockChange(wanted, Material.BARRIER.createBlockData());
    crawling.put(player.getUniqueId(), wanted);
  }

  private boolean canHoldBarrier(Block block) {
    return !block.isLiquid() && shapes.collisionTop(block) == BlockShapes.NO_COLLISION;
  }

  private static void restoreBlock(Player player, Location location) {
    if (player.isOnline() && location.getWorld().equals(player.getWorld())) {
      player.sendBlockChange(location, location.getBlock().getBlockData());
    }
  }

  /**
   * Stands a player up from any pose and puts them on their feet next to their seat.
   *
   * @param player the player
   * @return true if the player was sitting, lying or crawling
   */
  public boolean stand(Player player) {
    return stand(player, true);
  }

  /**
   * Stands a player up from any pose.
   *
   * @param player the player
   * @param moveToFeet whether to put the player on their feet next to their seat. Pass false when
   *     the player is being moved anyway, such as when they teleport or die, or when their seat
   *     block is gone.
   * @return true if the player was sitting, lying or crawling
   */
  public boolean stand(Player player, boolean moveToFeet) {
    UUID id = player.getUniqueId();
    if (crawling.containsKey(id)) {
      Location barrier = crawling.remove(id);
      if (barrier != null) restoreBlock(player, barrier);
      player.setPose(Pose.STANDING, false);
      return true;
    }
    Seated seat = seated.remove(id);
    if (seat == null) return false;
    occupied.remove(seat.surface().block(), id);
    if (seat.body() != null) seat.body().remove(player);
    seat.seat().removePassenger(player);
    seat.seat().remove();
    if (moveToFeet && player.isOnline() && !player.isDead()) {
      player.teleport(standingLocation(player, seat), TeleportCause.PLUGIN);
    }
    return true;
  }

  /**
   * Handles a player leaving their seat on their own, such as by sneaking. The seat is removed, and
   * the player is put on their feet next to it on the next tick, once the game has finished
   * dismounting them.
   *
   * @param player the player
   * @param vehicle what they got off
   */
  public void dismounted(Player player, Entity vehicle) {
    Seated seat = seated.get(player.getUniqueId());
    if (seat == null || !seat.seat().equals(vehicle)) return;
    seated.remove(player.getUniqueId());
    occupied.remove(seat.surface().block(), player.getUniqueId());
    if (seat.body() != null) seat.body().remove(player);
    seat.seat().remove();
    Location feet = standingLocation(player, seat);
    plugin
        .getServer()
        .getScheduler()
        .runTask(
            plugin,
            () -> {
              if (player.isOnline() && !player.isDead() && !player.isInsideVehicle()) {
                player.teleport(feet, TeleportCause.PLUGIN);
              }
            });
  }

  /**
   * Chooses where a player stands up: on the seat, on top of the seat block, or back where they
   * were before sitting, whichever has room first. They keep facing the way they are looking.
   */
  private Location standingLocation(Player player, Seated seat) {
    Location look = player.getLocation();
    Block block = seat.surface().block();
    List<Location> candidates = new ArrayList<>();
    candidates.add(at(block, seat.surface().y()));
    candidates.add(at(block, block.getY() + Math.max(1.0, seat.blockTop())));
    candidates.add(seat.returnTo().clone());
    for (Location candidate : candidates) {
      candidate.setYaw(look.getYaw());
      candidate.setPitch(look.getPitch());
      if (isRoomFree.test(candidate.getWorld(), playerBox(candidate))) return candidate;
    }
    return candidates.getLast();
  }

  private static Location at(Block block, double y) {
    return new Location(block.getWorld(), block.getX() + 0.5, y, block.getZ() + 0.5);
  }

  private static BoundingBox playerBox(Location feet) {
    double half = PLAYER_WIDTH / 2;
    return new BoundingBox(
        feet.getX() - half,
        feet.getY(),
        feet.getZ() - half,
        feet.getX() + half,
        feet.getY() + PLAYER_HEIGHT,
        feet.getZ() + half);
  }

  /**
   * Stands up whoever is sitting or lying on a block, without moving them.
   *
   * @param block the block
   */
  public void blockRemoved(Block block) {
    UUID id = occupied.get(block);
    if (id == null) return;
    Player player = plugin.getServer().getPlayer(id);
    if (player != null) {
      stand(player, false);
    } else {
      forget(id);
    }
  }

  /**
   * Stands up whoever owns a seat or lying body, without moving them. Used when the entity is about
   * to be unloaded or has died.
   *
   * @param entity the seat or body
   */
  public void entityGone(Entity entity) {
    for (Map.Entry<UUID, Seated> entry : List.copyOf(seated.entrySet())) {
      Seated seat = entry.getValue();
      boolean matches =
          seat.seat().equals(entity) || (seat.body() != null && seat.body().is(entity));
      if (!matches) continue;
      Player player = plugin.getServer().getPlayer(entry.getKey());
      if (player != null) {
        stand(player, false);
      } else {
        forget(entry.getKey());
      }
    }
  }

  /**
   * Finds the player a seat or lying body belongs to.
   *
   * @param entity the entity
   * @return the owner's id, or empty if the entity is not an active seat or body
   */
  public Optional<UUID> ownerOf(Entity entity) {
    for (Map.Entry<UUID, Seated> entry : seated.entrySet()) {
      Seated seat = entry.getValue();
      if (seat.seat().equals(entity) || (seat.body() != null && seat.body().is(entity))) {
        return Optional.of(entry.getKey());
      }
    }
    return Optional.empty();
  }

  /**
   * Gets the lying body of a player.
   *
   * @param player the player
   * @return the body, or empty if the player is not lying down
   */
  public Optional<LayBody> bodyOf(Player player) {
    Seated seat = seated.get(player.getUniqueId());
    return seat == null ? Optional.empty() : Optional.ofNullable(seat.body());
  }

  /**
   * Checks every pose and stands up players whose seat block changed, whose seat or body is gone,
   * or who are no longer riding their seat. Crawlers who started flying, gliding, riding or
   * swimming stop crawling.
   */
  public void tick() {
    for (Map.Entry<UUID, Seated> entry : List.copyOf(seated.entrySet())) {
      Player player = plugin.getServer().getPlayer(entry.getKey());
      if (player == null) {
        forget(entry.getKey());
        continue;
      }
      Seated seat = entry.getValue();
      Block block = seat.surface().block();
      boolean blockChanged =
          block.getType() != seat.blockType() || shapes.collisionTop(block) != seat.blockTop();
      boolean bodyGone = seat.body() != null && !seat.body().isValid();
      boolean seatGone = !seat.seat().isValid() || !seat.seat().getPassengers().contains(player);
      if (blockChanged || bodyGone || seatGone) {
        stand(player, false);
      } else if (seat.body() != null) {
        seat.body().keepInPlace();
      }
    }
    for (UUID id : List.copyOf(crawling.keySet())) {
      Player player = plugin.getServer().getPlayer(id);
      if (player == null) {
        crawling.remove(id);
      } else if (isBusy(player) || player.isInWater()) {
        stand(player, false);
      }
    }
  }

  /**
   * Keeps every lying player's own hands looking empty to them, see {@link LayBody}. The game sends
   * a player their real slots again whenever they change or a menu opens, so this runs every tick.
   */
  public void hideLyingHands() {
    for (Map.Entry<UUID, Seated> entry : seated.entrySet()) {
      LayBody body = entry.getValue().body();
      if (body == null) continue;
      Player player = plugin.getServer().getPlayer(entry.getKey());
      if (player != null) body.hideOwnHands(player);
    }
  }

  /** Stands everyone up and removes every seat and body, such as when the module shuts down. */
  public void standAll() {
    for (UUID id : List.copyOf(seated.keySet())) {
      Player player = plugin.getServer().getPlayer(id);
      if (player != null) {
        stand(player, true);
      } else {
        forget(id);
      }
    }
    for (UUID id : List.copyOf(crawling.keySet())) {
      Player player = plugin.getServer().getPlayer(id);
      if (player != null) {
        stand(player, false);
      } else {
        crawling.remove(id);
      }
    }
  }

  /** Drops a seat whose player is gone, removing its entities. */
  private void forget(UUID id) {
    Seated seat = seated.remove(id);
    if (seat == null) return;
    occupied.remove(seat.surface().block(), id);
    if (seat.body() != null) seat.body().removeEntity();
    seat.seat().remove();
  }

  /**
   * Checks whether a player is in a state that stops them taking a pose: riding something other
   * than their own seat, flying, gliding, swimming, sleeping, dead or spectating.
   */
  private boolean isBusy(Player player) {
    Seated seat = seated.get(player.getUniqueId());
    boolean ridingSomethingElse =
        player.isInsideVehicle() && (seat == null || !seat.seat().equals(player.getVehicle()));
    return ridingSomethingElse
        || player.isFlying()
        || player.isGliding()
        || player.isSwimming()
        || player.isSleeping()
        || player.isDead()
        || player.getGameMode() == GameMode.SPECTATOR;
  }
}
