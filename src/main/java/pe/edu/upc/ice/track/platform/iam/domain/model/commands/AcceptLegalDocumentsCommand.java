package pe.edu.upc.ice.track.platform.iam.domain.model.commands;

/**
 * Accept legal documents command.
 *
 * <p>Records that the authenticated account accepts the legal documents in force, for an account
 * registered before them or before their last change.</p>
 *
 * @param username        the username of the authenticated account; required
 * @param acceptedVersion the version of the legal documents the user was shown; required
 */
public record AcceptLegalDocumentsCommand(String username, String acceptedVersion) {

  /**
   * Validates that both values were supplied.
   */
  public AcceptLegalDocumentsCommand {
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("username must not be null or blank");
    }
    if (acceptedVersion == null || acceptedVersion.isBlank()) {
      throw new IllegalArgumentException("accepted_legal_version must not be null or blank");
    }
  }
}
