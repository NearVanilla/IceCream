package com.nearvanilla.iceCream.modules.howMany;

import com.nearvanilla.iceCream.IceCream;
import java.util.function.Consumer;

/**
 * Settings for the how many module, read from {@code modules.howmany}.
 *
 * @param defaultDistance the distance in blocks searched when none is given, more than 0 and at
 *     most {@code maxDistance}
 * @param maxDistance the largest distance in blocks that can be given, more than 0
 * @param messages the messages the command sends, as MiniMessage templates
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public record HowManyConfig(double defaultDistance, double maxDistance, Messages messages) {
  /** The distance searched when none is given and the setting is missing or invalid. */
  public static final double DEFAULT_DISTANCE = 20;

  /** The largest distance that can be given when the setting is missing or invalid. */
  public static final double DEFAULT_MAX_DISTANCE = 128;

  /** The default result message. */
  public static final String DEFAULT_RESULT =
      "<gray><white><entity></white> within <white><distance></white> blocks of you:"
          + " <white><count></white></gray>";

  /** The default message for a distance over the maximum. */
  public static final String DEFAULT_TOO_FAR =
      "<red>The distance can be at most <max> blocks.</red>";

  private static final String PATH = "modules.howmany.";

  /**
   * The messages the command sends, as MiniMessage templates.
   *
   * @param result the count, with {@code <count>}, {@code <entity>} and {@code <distance>}
   * @param tooFar sent when the distance given is over the maximum, with {@code <max>}
   */
  public record Messages(String result, String tooFar) {}

  /**
   * Reads the settings from the plugin config.
   *
   * @return the settings
   */
  public static HowManyConfig load() {
    Consumer<String> warn = IceCream.logger::warning;
    double max =
        parseMaxDistance(IceCream.config.get(PATH + "max-distance", DEFAULT_MAX_DISTANCE), warn);
    double fallback = Math.min(DEFAULT_DISTANCE, max);
    double defaultDistance =
        parseDefaultDistance(IceCream.config.get(PATH + "default-distance", fallback), max, warn);
    return new HowManyConfig(
        defaultDistance,
        max,
        new Messages(
            IceCream.config.getString(PATH + "messages.result", DEFAULT_RESULT),
            IceCream.config.getString(PATH + "messages.too-far", DEFAULT_TOO_FAR)));
  }

  /**
   * Reads the largest distance that can be given. A value that is not a number more than 0 falls
   * back to {@value #DEFAULT_MAX_DISTANCE}, with a warning.
   *
   * @param value the configured value
   * @param warn receives a warning when the value is not used as given
   * @return the largest distance in blocks
   */
  public static double parseMaxDistance(Object value, Consumer<String> warn) {
    if (!(value instanceof Number number) || !(number.doubleValue() > 0)) {
      warn.accept(
          "Invalid "
              + PATH
              + "max-distance, it must be a number more than 0; using "
              + DistanceFormat.format(DEFAULT_MAX_DISTANCE)
              + ".");
      return DEFAULT_MAX_DISTANCE;
    }
    return number.doubleValue();
  }

  /**
   * Reads the distance searched when none is given. A value that is not a number more than 0 falls
   * back to {@value #DEFAULT_DISTANCE} (or the maximum, if that is smaller), and one over the
   * maximum is lowered to it, each with a warning.
   *
   * @param value the configured value
   * @param max the largest distance that can be given
   * @param warn receives a warning when the value is not used as given
   * @return the default distance in blocks
   */
  public static double parseDefaultDistance(Object value, double max, Consumer<String> warn) {
    if (!(value instanceof Number number) || !(number.doubleValue() > 0)) {
      double fallback = Math.min(DEFAULT_DISTANCE, max);
      warn.accept(
          "Invalid "
              + PATH
              + "default-distance, it must be a number more than 0; using "
              + DistanceFormat.format(fallback)
              + ".");
      return fallback;
    }
    if (number.doubleValue() > max) {
      warn.accept(
          PATH
              + "default-distance can be at most max-distance; using "
              + DistanceFormat.format(max)
              + ".");
      return max;
    }
    return number.doubleValue();
  }
}
