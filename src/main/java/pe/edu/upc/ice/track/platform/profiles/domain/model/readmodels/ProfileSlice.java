package pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels;

import java.util.List;

/**
 * A run of profiles read from a directory, with the number of profiles matching across every run.
 *
 * @param content       the profiles of this run
 * @param totalElements total number of profiles matching the same criteria
 * @param <T>           the kind of profile
 */
public record ProfileSlice<T>(List<T> content, long totalElements) {

  /**
   * Validates and copies the content.
   *
   * @throws IllegalArgumentException when the content is missing or the total is negative
   */
  public ProfileSlice {
    if (content == null) {
      throw new IllegalArgumentException("Slice content must not be null");
    }
    if (totalElements < 0) {
      throw new IllegalArgumentException("Slice total must not be negative");
    }
    content = List.copyOf(content);
  }
}
