package pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects;

/**
 * The legal documents an account accepts: the privacy policy, the terms of service, the data
 * processing agreement and the compliance center, published together on the landing page.
 *
 * <p>They are versioned as a set by the date they were published. Changing any of them publishes a
 * new version, and every account must accept that version again before it keeps using the
 * platform.</p>
 */
public final class LegalDocuments {

  /** Version of the documents in force: the date they were published, ISO-8601. */
  public static final String CURRENT_VERSION = "2026-12-04";

  private LegalDocuments() {
  }

  /**
   * Tells whether a version is the one in force.
   *
   * @param version the version a client says the user accepted; may be {@code null}
   * @return {@code true} only for the current version
   */
  public static boolean isCurrent(String version) {
    return version != null && CURRENT_VERSION.equals(version.trim());
  }
}
