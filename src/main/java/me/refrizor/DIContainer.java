package me.refrizor;

import me.refrizor.staff.StaffPlayerService;

public class DIContainer {
  private final StaffPlayerService staffPlayerService;

  public DIContainer(StaffPlayerService staffPlayerService) {
    this.staffPlayerService = staffPlayerService;
  }

  public StaffPlayerService getStaffPlayerService() {
    return staffPlayerService;
  }
}
