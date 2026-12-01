package me.refrizor.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/** Loads message templates once and publishes an immutable snapshot on reload. */
public final class MessageService {
  private static final String RESOURCE = "/messages.yml";
  private final MiniMessage miniMessage = MiniMessage.miniMessage();
  private final Path file;
  private final Logger logger;
  private volatile Snapshot snapshot;

  public MessageService(Path file, Logger logger)
      throws IOException, InvalidConfigurationException {
    this.file = Objects.requireNonNull(file);
    this.logger = Objects.requireNonNull(logger);
    reload();
  }

  public synchronized void reload() throws IOException, InvalidConfigurationException {
    if (Files.notExists(file)) {
      try (InputStream resource = openDefaults()) {
        Files.copy(resource, file);
      }
    }

    var defaults = new YamlConfiguration();
    try (var reader = new InputStreamReader(openDefaults(), StandardCharsets.UTF_8)) {
      defaults.load(reader);
    }
    var configured = new YamlConfiguration();
    try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      configured.load(reader);
    }

    Map<MessageKey, String> templates = new EnumMap<>(MessageKey.class);
    for (MessageKey key : MessageKey.values()) {
      templates.put(key, resolve(configured, defaults, key.path()));
    }

    String visibilityValue = resolve(configured, defaults, "prefix.visibility");
    PrefixVisibility visibility;
    try {
      visibility = PrefixVisibility.valueOf(visibilityValue.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      logger.warning("Invalid prefix.visibility in messages.yml; using the bundled default.");
      visibility = PrefixVisibility.valueOf(
          requiredDefault(defaults, "prefix.visibility").trim().toUpperCase(Locale.ROOT));
    }

    Component prefix = miniMessage.deserialize(resolve(configured, defaults, "prefix.tag"));
    snapshot = new Snapshot(Map.copyOf(templates), prefix, visibility);
  }

  public String raw(MessageKey key) {
    return snapshot.templates().get(key);
  }

  public Component get(MessageKey key, TagResolver... placeholders) {
    Snapshot current = snapshot;
    // Resolve the manual tag even when automatic prefixes are disabled. Tracking the
    // actual tag resolution also distinguishes escaped literal text from a prefix.
    boolean[] explicitPrefix = {false};
    TagResolver prefixResolver = TagResolver.resolver("prefix", (args, context) -> {
      explicitPrefix[0] = true;
      return Tag.selfClosingInserting(current.prefix());
    });
    TagResolver resolver = TagResolver.builder()
        .resolvers(placeholders)
        .resolver(prefixResolver)
        .build();

    Component message = miniMessage.deserialize(current.templates().get(key), resolver);
    boolean automatic = current.visibility() == PrefixVisibility.ALL
        || (current.visibility() == PrefixVisibility.SUCCESSFUL && key.successful());

    if (automatic && !explicitPrefix[0] && !current.prefix().equals(Component.empty())) {
      return Component.empty().append(current.prefix()).append(Component.space()).append(message);
    }
    return message;
  }

  public void send(Audience audience, MessageKey key, TagResolver... placeholders) {
    audience.sendMessage(get(key, placeholders));
  }

  private String resolve(YamlConfiguration configured, YamlConfiguration defaults, String path) {
    String fallback = requiredDefault(defaults, path);
    Object value = configured.get(path);
    if (value == null) {
      return fallback;
    }
    if (value instanceof String text) {
      return text;
    }
    logger.warning("Expected a string at messages.yml:" + path + "; using the bundled default.");
    return fallback;
  }

  private static String requiredDefault(YamlConfiguration defaults, String path) {
    if (defaults.get(path) instanceof String text) {
      return text;
    }
    throw new IllegalStateException("Missing or invalid bundled message: " + path);
  }

  private static InputStream openDefaults() {
    return Objects.requireNonNull(
        MessageService.class.getResourceAsStream(RESOURCE), "Missing bundled messages.yml");
  }

  private enum PrefixVisibility {
    ALL, SUCCESSFUL, NONE
  }

  private record Snapshot(
      Map<MessageKey, String> templates, Component prefix, PrefixVisibility visibility) {}
}
