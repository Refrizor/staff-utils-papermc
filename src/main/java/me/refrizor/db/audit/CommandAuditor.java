package me.refrizor.db.audit;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Instruments execution callbacks at registration, without changing parsing or requirements. */
public final class CommandAuditor {
  private final AuditRecorder recorder;
  private final Logger logger;

  public CommandAuditor(AuditRecorder recorder, Logger logger) {
    this.recorder = recorder;
    this.logger = logger;
  }

  public CommandNode<CommandSourceStack> wrap(CommandNode<CommandSourceStack> root) {
    return wrap(root, root.getName(), new IdentityHashMap<>());
  }

  private CommandNode<CommandSourceStack> wrap(CommandNode<CommandSourceStack> node,
      String path, Map<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>> copies) {
    if (copies.containsKey(node)) return copies.get(node);
    var builder = node.createBuilder();
    if (node.getCommand() != null) {
      builder.executes(ctx -> execute(path, ctx, node.getCommand()));
    }
    if (node.getRedirect() != null) {
      builder.forward(wrap(node.getRedirect(), path, copies), node.getRedirectModifier(), node.isFork());
    }
    // Install the copy before following children, so redirects back to ancestors work.
    var copy = builder.build();
    copies.put(node, copy);
    for (var child : node.getChildren()) {
      copy.addChild(wrap(child, path + " " + child.getName(), copies));
    }
    return copy;
  }

  private int execute(String action, CommandContext<CommandSourceStack> context,
      Command<CommandSourceStack> command) throws CommandSyntaxException {
    AuditRequest snapshot = snapshot(context.getSource(), action);
    try {
      int result = command.run(context);
      record(snapshot, result > 0 ? AuditResult.SUCCEEDED : AuditResult.FAILED, null);
      return result;
    } catch (CommandSyntaxException | RuntimeException e) {
      record(snapshot, AuditResult.FAILED, e.getClass().getSimpleName());
      throw e;
    }
  }

  AuditRequest snapshot(CommandSourceStack source, String action) {
    var sender = source.getSender();
    UUID actor = sender instanceof Player player ? player.getUniqueId()
        : UUID.nameUUIDFromBytes(("stafftools:sender:" + sender.getClass().getName() + ":" + sender.getName())
            .getBytes(StandardCharsets.UTF_8));
    return new AuditRequest(actor, action,
        source.getLocation().getWorld().getName(), AuditResult.SUCCEEDED, null, sender.getName());
  }

  void record(AuditRequest snapshot, AuditResult result, String reason) {
    try {
      recorder.record(new AuditRequest(snapshot.subjectActorId(), snapshot.action(),
          snapshot.worldName(), result, reason, snapshot.metadata()))
          .whenComplete((entry, error) -> {
            if (error != null) logger.log(Level.SEVERE, "Unable to persist command audit: " + snapshot.action(), error);
          });
    } catch (RuntimeException error) {
      logger.log(Level.SEVERE, "Unable to queue command audit: " + snapshot.action(), error);
    }
  }
}
