package me.refrizor.db.audit;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import java.util.Collection;

public final class AuditedBasicCommand implements BasicCommand {
  private final String action;
  private final BasicCommand delegate;
  private final CommandAuditor auditor;

  public AuditedBasicCommand(String action, BasicCommand delegate, CommandAuditor auditor) {
    this.action = action;
    this.delegate = delegate;
    this.auditor = auditor;
  }

  @Override
  public void execute(CommandSourceStack source, String[] args) {
    var snapshot = auditor.snapshot(source, action);
    if (!delegate.canUse(source.getSender())) {
      auditor.record(snapshot, AuditResult.DENIED, "Permission denied");
      return;
    }
    try {
      delegate.execute(source, args);
      auditor.record(snapshot, AuditResult.SUCCEEDED, null);
    } catch (RuntimeException e) {
      auditor.record(snapshot, AuditResult.FAILED, e.getClass().getSimpleName());
      throw e;
    }
  }

  @Override public Collection<String> suggest(CommandSourceStack source, String[] args) {
    return delegate.suggest(source, args);
  }
  @Override public boolean canUse(CommandSender sender) { return delegate.canUse(sender); }
  @Override public String permission() { return delegate.permission(); }
}
