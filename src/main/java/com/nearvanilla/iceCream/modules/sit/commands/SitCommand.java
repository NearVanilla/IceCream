package com.nearvanilla.iceCream.modules.sit.commands;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import com.nearvanilla.iceCream.modules.sit.PoseResult;
import com.nearvanilla.iceCream.modules.sit.SeatSurface;
import com.nearvanilla.iceCream.modules.sit.SeatSurface.BlockShapes;
import com.nearvanilla.iceCream.modules.sit.SitConfig;
import com.nearvanilla.iceCream.modules.sit.SitMessages;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import com.nearvanilla.iceCream.utils.ActionBarUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;

/**
 * The {@code /sit}, {@code /sit toggle}, {@code /lay} and {@code /crawl} commands. Running the
 * command for the pose a player is already in stands them up. Running it for another pose switches
 * to that pose.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
@SuppressWarnings("unused")
public class SitCommand {
  private final SitConfig config;
  private final SitStore store;
  private final PoseManager manager;
  private final BlockShapes shapes;

  /**
   * Creates the commands.
   *
   * @param config the module settings
   * @param store stores whether players turned click to sit off
   * @param manager the poses
   * @param shapes reads block collision shapes
   */
  public SitCommand(SitConfig config, SitStore store, PoseManager manager, BlockShapes shapes) {
    this.config = config;
    this.store = store;
    this.manager = manager;
    this.shapes = shapes;
  }

  /**
   * Sits the player down where they stand, or stands them up if they are sitting.
   *
   * @param source the command source
   */
  @Command("sit")
  @CommandDescription("Sit down where you stand, or stand back up.")
  @Permission("icecream.modules.sit.sit")
  public void sit(CommandSourceStack source) {
    Player player = requirePlayer(source);
    if (player == null || standIfAlready(player, Kind.SIT)) return;
    Optional<SeatSurface> surface = SeatSurface.forFeet(player.getLocation(), shapes);
    if (surface.isEmpty()) {
      player.sendMessage(SitMessages.refused(PoseResult.NOT_ON_GROUND));
      return;
    }
    tell(player, manager.sit(player, surface.get()));
  }

  /**
   * Lays the player down where they stand, or gets them up if they are lying down.
   *
   * @param source the command source
   */
  @Command("lay")
  @CommandDescription("Lie down where you stand, or get back up.")
  @Permission("icecream.modules.sit.lay")
  public void lay(CommandSourceStack source) {
    Player player = requirePlayer(source);
    if (player == null || standIfAlready(player, Kind.LAY)) return;
    Optional<SeatSurface> surface = SeatSurface.forFeet(player.getLocation(), shapes);
    if (surface.isEmpty()) {
      player.sendMessage(SitMessages.refused(PoseResult.NOT_ON_GROUND));
      return;
    }
    tell(player, manager.lay(player, surface.get()));
  }

  /**
   * Makes the player crawl, or stops them crawling.
   *
   * @param source the command source
   */
  @Command("crawl")
  @CommandDescription("Start crawling, or stop.")
  @Permission("icecream.modules.sit.crawl")
  public void crawl(CommandSourceStack source) {
    Player player = requirePlayer(source);
    if (player == null || standIfAlready(player, Kind.CRAWL)) return;
    PoseResult result = manager.crawl(player);
    if (result == PoseResult.DONE) {
      ActionBarUtils.send(player, SitMessages.STOP_CRAWLING);
    } else {
      player.sendMessage(SitMessages.refused(result));
    }
  }

  /**
   * Turns sitting by clicking blocks off or on for the player.
   *
   * @param source the command source
   */
  @Command("sit toggle")
  @CommandDescription("Turn sitting by clicking stairs, slabs and other seats off or on.")
  @Permission("icecream.modules.sit.toggle")
  public void toggle(CommandSourceStack source) {
    Player player = requirePlayer(source);
    if (player == null) return;
    if (!config.clickToSit()) {
      player.sendMessage(SitMessages.CLICK_TURNED_OFF_SERVER_WIDE);
      return;
    }
    boolean disable = !store.isClickDisabled(player);
    store.setClickDisabled(player, disable);
    player.sendMessage(disable ? SitMessages.CLICK_DISABLED : SitMessages.CLICK_ENABLED);
  }

  /**
   * Stands the player up if they are in a pose. Returns true when they were already in the pose
   * asked for, so the command only stands them up.
   */
  private boolean standIfAlready(Player player, Kind kind) {
    Optional<Kind> current = manager.poseOf(player);
    if (current.isEmpty()) return false;
    manager.stand(player);
    return current.get() == kind;
  }

  private static void tell(Player player, PoseResult result) {
    if (result != PoseResult.DONE) player.sendMessage(SitMessages.refused(result));
  }

  private static Player requirePlayer(CommandSourceStack source) {
    if (source.getSender() instanceof Player player) return player;
    source.getSender().sendMessage(SitMessages.PLAYERS_ONLY);
    return null;
  }
}
