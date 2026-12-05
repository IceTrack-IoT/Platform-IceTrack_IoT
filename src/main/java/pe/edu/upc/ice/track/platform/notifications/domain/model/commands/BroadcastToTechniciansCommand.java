package pe.edu.upc.ice.track.platform.notifications.domain.model.commands;

/**
 * Command to push a general notice to every technician's device, through the technicians' topic.
 *
 * <p>The notice reaches every device subscribed to the topic, which anyone holding the app's Firebase
 * configuration can join, so it must carry no personal data. It is not stored in anybody's inbox.</p>
 *
 * @param title the title of the notice; 1 to {@value #MAX_TITLE_LENGTH} characters
 * @param body  the text of the notice; 1 to {@value #MAX_BODY_LENGTH} characters
 */
public record BroadcastToTechniciansCommand(String title, String body) {

  /** Longest title a notice holds. */
  public static final int MAX_TITLE_LENGTH = 65;

  /** Longest text a notice holds. */
  public static final int MAX_BODY_LENGTH = 240;

  /**
   * Validates and strips the title and the text.
   *
   * @throws IllegalArgumentException when either is blank or too long
   */
  public BroadcastToTechniciansCommand {
    title = required(title, "title", MAX_TITLE_LENGTH);
    body = required(body, "body", MAX_BODY_LENGTH);
  }

  private static String required(String value, String name, int maxLength) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("The %s of a broadcast must not be blank".formatted(name));
    }
    var stripped = value.strip();
    if (stripped.length() > maxLength) {
      throw new IllegalArgumentException(
          "The %s of a broadcast must not exceed %d characters".formatted(name, maxLength));
    }
    return stripped;
  }
}
