package me.refrizor.db.audit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommandAuditorTest {
  AuditLogRepository repository;
  CommandAuditor auditor;
  CommandSourceStack source;
  Player sender;

  @BeforeEach void setup() {
    repository = mock(AuditLogRepository.class);
    when(repository.record(any())).thenReturn(CompletableFuture.completedFuture(null));
    auditor = new CommandAuditor(new AuditRecorder(repository), Logger.getLogger("test"));
    source = mock(CommandSourceStack.class);
    sender = mock(Player.class);
    when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
    when(sender.getName()).thenReturn("Staff");
    when(source.getSender()).thenReturn(sender);
    var world = mock(World.class);
    when(world.getName()).thenReturn("world");
    when(source.getLocation()).thenReturn(new Location(world, 0, 0, 0));
  }

  @Test void wrapsNestedCommandsAndPreservesRequirementsAndRedirects() throws Exception {
    var root = LiteralArgumentBuilder.<CommandSourceStack>literal("staff")
        .then(LiteralArgumentBuilder.<CommandSourceStack>literal("list").executes(ctx -> 1))
        .then(LiteralArgumentBuilder.<CommandSourceStack>literal("private").requires(s -> false).executes(ctx -> 1))
        .build();
    root.addChild(LiteralArgumentBuilder.<CommandSourceStack>literal("alias").redirect(root).build());
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    dispatcher.getRoot().addChild(auditor.wrap(root));
    assertEquals(1, dispatcher.execute("staff alias list", source));
    verify(repository).record(argThat(input -> input.action().equals("staff list") && input.result().equals("SUCCEEDED")));
    assertThrows(Exception.class, () -> dispatcher.execute("staff private", source));
    verifyNoMoreInteractions(repository);
  }

  @Test void preservesExceptionsAndRecordsFailure() {
    var failure = new IllegalStateException("failed");
    var root = LiteralArgumentBuilder.<CommandSourceStack>literal("fail").executes(ctx -> { throw failure; }).build();
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    dispatcher.getRoot().addChild(auditor.wrap(root));
    assertSame(failure, assertThrows(IllegalStateException.class, () -> dispatcher.execute("fail", source)));
    verify(repository).record(argThat(input -> input.result().equals("FAILED")));
  }

  @Test void basicWrapperPreservesPermissionsAndSuggestionsAndSupportsConsole() {
    var delegate = mock(BasicCommand.class);
    when(delegate.permission()).thenReturn("stafftools.fly");
    when(delegate.canUse(sender)).thenReturn(true);
    when(delegate.suggest(eq(source), any())).thenReturn(List.of("option"));
    var wrapped = new AuditedBasicCommand("fly", delegate, auditor);
    assertEquals("stafftools.fly", wrapped.permission());
    assertTrue(wrapped.canUse(sender));
    assertEquals(List.of("option"), wrapped.suggest(source, new String[0]));
    var console = mock(CommandSender.class);
    when(console.getName()).thenReturn("CONSOLE");
    when(source.getSender()).thenReturn(console);
    when(delegate.canUse(console)).thenReturn(true);
    wrapped.execute(source, new String[0]);
    verify(delegate).execute(eq(source), any());
    verify(repository).record(argThat(input -> input.subjectActorId() != null && input.metadata().equals("CONSOLE")));
  }

  @Test void zeroResultIsFailedAndBasicDenialDoesNotExecute() throws Exception {
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    dispatcher.getRoot().addChild(auditor.wrap(LiteralArgumentBuilder.<CommandSourceStack>literal("zero").executes(ctx -> 0).build()));
    assertEquals(0, dispatcher.execute("zero", source));
    verify(repository).record(argThat(input -> input.result().equals("FAILED")));
    var delegate = mock(BasicCommand.class);
    new AuditedBasicCommand("fly", delegate, auditor).execute(source, new String[0]);
    verify(delegate, never()).execute(any(), any());
    verify(repository).record(argThat(input -> input.result().equals("DENIED")));
  }

  @Test void persistenceFailureDoesNotChangeCommandResult() throws Exception {
    when(repository.record(any())).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("database failed")));
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    dispatcher.getRoot().addChild(auditor.wrap(LiteralArgumentBuilder.<CommandSourceStack>literal("ok").executes(ctx -> 1).build()));
    assertEquals(1, dispatcher.execute("ok", source));
  }
}
