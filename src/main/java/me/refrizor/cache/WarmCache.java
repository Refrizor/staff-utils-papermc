package me.refrizor.cache;

public interface WarmCache {
  void warmDryRun();
  void warmup();
  boolean isWarmed();
}
