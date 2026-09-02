package me.refrizor.cache;

import me.refrizor.staff.StaffPlayerService;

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
