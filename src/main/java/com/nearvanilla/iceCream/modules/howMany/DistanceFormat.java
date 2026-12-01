package com.nearvanilla.iceCream.modules.howMany;

import java.math.BigDecimal;

/**
 * Formats distances in blocks for messages, without a trailing {@code .0} on whole numbers.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class DistanceFormat {
  private DistanceFormat() {}

  /**
   * Formats a distance, such as {@code 20} or {@code 12.5}.
   *
   * @param distance the distance in blocks
   * @return the distance as text
   */
  public static String format(double distance) {
    return BigDecimal.valueOf(distance).stripTrailingZeros().toPlainString();
  }
}
