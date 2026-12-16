package com.nearvanilla.iceCream.modules.villagerOptimisation;

/**
 * Why the module froze a villager, stored on the villager by {@link FreezeStore}.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public enum FreezeReason {
  /** The villager cannot leave a 1x1 space. */
  CONFINED,
  /** A player named the villager with a trigger name tag. */
  NAME_TAG
}
