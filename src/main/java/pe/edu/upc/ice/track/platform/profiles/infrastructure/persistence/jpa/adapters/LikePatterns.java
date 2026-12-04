package pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.adapters;

import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;

/**
 * Turns a search term into a {@code LIKE} pattern of the directory queries.
 *
 * <p>The term is matched anywhere in the searchable text, and taken literally: {@code %} and
 * {@code _} typed by the caller are escaped with {@value #ESCAPE}, which the queries declare with
 * {@code escape '!'}.</p>
 */
final class LikePatterns {

  /** Escape character the directory queries declare. */
  static final char ESCAPE = '!';

  private LikePatterns() {
  }

  /**
   * @param term the search term
   * @return a pattern matching any text that contains the term
   */
  static String containing(SearchTerm term) {
    var escaped = term.value()
        .replace(String.valueOf(ESCAPE), "" + ESCAPE + ESCAPE)
        .replace("%", ESCAPE + "%")
        .replace("_", ESCAPE + "_");
    return "%" + escaped + "%";
  }
}
