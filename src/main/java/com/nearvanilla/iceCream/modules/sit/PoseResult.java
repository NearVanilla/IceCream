package com.nearvanilla.iceCream.modules.sit;

/**
 * The outcome of asking a player to sit, lay down or crawl.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public enum PoseResult {
  /** The player took the pose. */
  DONE,
  /** Another player is already sitting or lying on that block. */
  OCCUPIED,
  /** A block above the seat would be inside the player. */
  NO_ROOM,
  /** The player is not standing on a block. */
  NOT_ON_GROUND,
  /** The player is riding, flying, gliding, swimming, sleeping, dead or spectating. */
  BUSY
}
