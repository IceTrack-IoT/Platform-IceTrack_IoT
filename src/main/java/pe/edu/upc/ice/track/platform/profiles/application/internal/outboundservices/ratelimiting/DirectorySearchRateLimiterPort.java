package pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.ratelimiting;

/**
 * Outbound port limiting how often one caller may read the technician and owner directories, so the
 * directories cannot be walked whole by repeating searches.
 */
public interface DirectorySearchRateLimiterPort {

  /** Seconds a caller that used up its quota is asked to wait, sent in {@code Retry-After}. */
  long RETRY_AFTER_SECONDS = 60;

  /**
   * Records one read for the key, when the limit allows it.
   *
   * @param key the caller being limited, such as a username; required
   * @return {@code true} when the read is allowed, {@code false} when the caller has used up its quota
   *         for the current window
   */
  boolean tryAcquire(String key);
}
