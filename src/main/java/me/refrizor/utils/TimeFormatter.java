package me.refrizor.utils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeFormatter {
  public static final DateTimeFormatter MONTH_DAY_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy");

  public static final DateTimeFormatter MONTH_DAY_YEAR_TIME =
      DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm");

  public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

  public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

  private TimeFormatter() {}

  public static String formatUnixTimestamp(long unixTime) {
    return formatUnixTimestamp(unixTime, MONTH_DAY_YEAR);
  }

  public static String formatUnixTimestamp(long unixTime, DateTimeFormatter formatter) {
    return Instant.ofEpochMilli(unixTime).atZone(ZoneId.systemDefault()).format(formatter);
  }
}
