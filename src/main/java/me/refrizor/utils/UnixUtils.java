package me.refrizor.utils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class UnixUtils {
  public static String formatUnixTimestamp(long unixTime) {
    return Instant.ofEpochMilli(unixTime)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy"));
  }

  public static String formatUnixTimestamp(long unixTime, TimeFormatKind formatKind) {
    return Instant.ofEpochMilli(unixTime)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(formatKind.getPattern()));
  }

  public enum TimeFormatKind {
    MONTH_DAY_YEAR("MMM d, yyyy"),
    MONTH_DAY_YEAR_HOUR_MINUTE("MMM d, yyyy HH:mm");

    private final String pattern;

    TimeFormatKind(String pattern) {
      this.pattern = pattern;
    }

    public String getPattern() {
      return pattern;
    }
  }
}
