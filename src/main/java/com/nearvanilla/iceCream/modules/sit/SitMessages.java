package com.nearvanilla.iceCream.modules.sit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * The messages the sit module sends, as MiniMessage templates.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class SitMessages {
  private static final MiniMessage MM = MiniMessage.miniMessage();

  public static final Component PLAYERS_ONLY =
      MM.deserialize("<red>This command can only be used by players.</red>");
  public static final Component CLICK_DISABLED =
      MM.deserialize(
          "<gray>Clicking blocks no longer sits you down. You can still use /sit."
              + " <aqua>[<click:run_command:'/sit toggle'><hover:show_text:'Turn click to sit back"
              + " on'>Undo</hover></click>]</aqua></gray>");
  public static final Component CLICK_ENABLED =
      MM.deserialize("<green>Clicking stairs, slabs and other seats sits you down again.</green>");
  public static final Component CLICK_TURNED_OFF_SERVER_WIDE =
      MM.deserialize(
          "<gray>Click to sit is turned off on this server. You can still use /sit.</gray>");
  public static final Component STOP_LAYING = MM.deserialize("<gray>Sneak to get up.</gray>");
  public static final Component STOP_CRAWLING =
      MM.deserialize("<gray>Sneak or run /crawl to stop crawling.</gray>");

  private SitMessages() {}

  /**
   * Gets the message telling a player why they could not take a pose.
   *
   * @param result why the pose was refused
   * @return the message
   */
  public static Component refused(PoseResult result) {
    return switch (result) {
      case OCCUPIED -> MM.deserialize("<red>Someone is already there.</red>");
      case NO_ROOM -> MM.deserialize("<red>There is not enough room there.</red>");
      case NOT_ON_GROUND -> MM.deserialize("<red>You need to be standing on a block.</red>");
      case BUSY -> MM.deserialize("<red>You can't do that right now.</red>");
      case DONE -> Component.empty();
    };
  }
}
