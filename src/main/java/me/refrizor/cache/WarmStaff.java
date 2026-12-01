package me.refrizor.cache;

import me.refrizor.player.StaffPlayerService;

public class WarmStaff implements WarmCache {
  private final StaffPlayerService staffPlayerService;
  public WarmStaff(StaffPlayerService staffPlayerService) {
    this.staffPlayerService = staffPlayerService;
  }

  @Override
  public void warmDryRun() {

  }

  @Override
  public boolean isWarmed() {
    return false;
  }

  @Override
  public void warmup() {
    staffPlayerService.getAllStaffPlayers();
  }
}
