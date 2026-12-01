package me.refrizor.messages;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class MessageServiceTest {
  @TempDir Path directory;

  private MessageService service() throws Exception {
    return new MessageService(directory.resolve("messages.yml"), Logger.getLogger("messages-test"));
  }

  private void configure(String yaml) throws Exception {
    Files.writeString(directory.resolve("messages.yml"), yaml);
  }

  private String text(MessageService service, MessageKey key) {
    return PlainTextComponentSerializer.plainText().serialize(service.get(key));
  }

  @Test
  void generatesDefaultsAndEveryKeyHasATemplate() throws Exception {
    var messages = service();
    assertTrue(Files.isRegularFile(directory.resolve("messages.yml")));
    for (MessageKey key : MessageKey.values()) {
      assertFalse(messages.raw(key).isBlank(), key.path());
      assertFalse(text(messages, key).isBlank(), key.path());
    }
    assertEquals("[Staff] Flight has been enabled.", text(messages, MessageKey.FLIGHT_ENABLED));
    assertEquals("[Staff] You must be a player to execute this command.",
        text(messages, MessageKey.PLAYER_ONLY));
  }

  @Test
  void successfulModePrefixesOnlySuccessAndUsesFallbacks() throws Exception {
    configure("""
        prefix:
          visibility: successful
        commands:
          flight:
            enabled: "Custom flight!"
        """);
    var messages = service();
    assertEquals("[Staff] Custom flight!", text(messages, MessageKey.FLIGHT_ENABLED));
    assertEquals("You must be a player to execute this command.",
        text(messages, MessageKey.PLAYER_ONLY));
    assertEquals("[Staff] Vanish state disabled.", text(messages, MessageKey.VANISH_DISABLED));
    assertEquals("Usage: /vanish", text(messages, MessageKey.VANISH_USAGE));
  }

  @Test
  void manualPrefixWorksInEveryModeWithoutDuplication() throws Exception {
    for (String mode : new String[] {"all", "successful", "none"}) {
      configure("""
          prefix:
            tag: "<aqua>[Custom]</aqua>"
            visibility: %s
          common:
            player-only: "Error: <prefix>"
          commands:
            flight:
              enabled: "Flight <prefix> enabled"
          """.formatted(mode));
      var messages = service();
      assertEquals("Error: [Custom]", text(messages, MessageKey.PLAYER_ONLY));
      assertEquals("Flight [Custom] enabled", text(messages, MessageKey.FLIGHT_ENABLED));
    }
    assertEquals("Flight has been disabled.", text(service(), MessageKey.FLIGHT_DISABLED));
  }

  @Test
  void placeholdersDoNotInterpretUserTextAsTags() throws Exception {
    configure("""
        commands:
          flight:
            enabled: "Hello <player>"
        """);
    var messages = service();
    var rendered = messages.get(MessageKey.FLIGHT_ENABLED,
        Placeholder.unparsed("player", "<prefix>"));
    assertEquals("[Staff] Hello <prefix>",
        PlainTextComponentSerializer.plainText().serialize(rendered));
  }

  @Test
  void reloadReplacesSnapshotOnlyAfterSuccessfulParsing() throws Exception {
    var messages = service();
    configure("""
        prefix:
          visibility: none
        commands:
          flight:
            enabled: "Updated"
        """);
    messages.reload();
    assertEquals("Updated", text(messages, MessageKey.FLIGHT_ENABLED));
    configure("prefix: [");
    assertThrows(InvalidConfigurationException.class, messages::reload);
    assertEquals("Updated", text(messages, MessageKey.FLIGHT_ENABLED));
  }

  @Test
  void invalidTypesAndVisibilityFallBackToDefaults() throws Exception {
    configure("""
        prefix:
          visibility: unknown
          tag: [bad, type]
        commands:
          flight:
            enabled: 123
        """);
    assertEquals("[Staff] Flight has been enabled.", text(service(), MessageKey.FLIGHT_ENABLED));
  }
}
