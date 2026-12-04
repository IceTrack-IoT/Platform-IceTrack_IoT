package pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Text a directory is searched with, in the form every searchable text is stored in.
 *
 * <p>Both sides of a search go through {@link #normalize(String)}: lower case, without diacritics and
 * with single spaces, so "pena" finds "Peña" and "ANA  torres" finds "Ana Torres". A term is between
 * {@value #MIN_LENGTH} and {@value #MAX_LENGTH} characters once stripped: shorter would match nearly
 * everyone, which only helps to enumerate the directory.</p>
 *
 * @param value the normalized term; never blank
 */
public record SearchTerm(String value) {

  /** Fewest characters a term holds. */
  public static final int MIN_LENGTH = 2;

  /** Most characters a term holds. */
  public static final int MAX_LENGTH = 100;

  private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
  private static final Pattern SPACES = Pattern.compile("\\s+");

  /**
   * Validates the length of the term and normalizes it.
   *
   * @throws IllegalArgumentException when the term is missing, or shorter or longer than allowed once
   *                                  stripped
   */
  public SearchTerm {
    var stripped = value == null ? "" : value.strip();
    if (stripped.length() < MIN_LENGTH || stripped.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "Parameter 'search' must hold between %d and %d characters".formatted(MIN_LENGTH, MAX_LENGTH));
    }
    value = normalize(stripped);
  }

  /**
   * Reads an optional term.
   *
   * @param text the text typed by the caller, may be {@code null} or blank
   * @return the term, or {@code null} when nothing was typed
   * @throws IllegalArgumentException when the text is shorter or longer than allowed once stripped
   */
  public static SearchTerm ofNullable(String text) {
    return text == null || text.isBlank() ? null : new SearchTerm(text);
  }

  /**
   * Puts a text in the form searches compare: lower case, without diacritics, with single spaces and
   * no space at either end.
   *
   * @param text the text, may be {@code null}
   * @return the normalized text, empty for {@code null}
   */
  public static String normalize(String text) {
    if (text == null) {
      return "";
    }
    var decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
    var plain = DIACRITICS.matcher(decomposed).replaceAll("");
    return SPACES.matcher(plain.toLowerCase(Locale.ROOT)).replaceAll(" ").strip();
  }

  /**
   * Builds the searchable text of several fields, so a term matches any of them.
   *
   * @param fields the fields, in the order they are compared; {@code null} fields are skipped
   * @return the normalized fields joined by single spaces
   */
  public static String searchableTextOf(String... fields) {
    var text = new StringBuilder();
    for (var field : fields) {
      var normalized = normalize(field);
      if (!normalized.isEmpty()) {
        if (!text.isEmpty()) {
          text.append(' ');
        }
        text.append(normalized);
      }
    }
    return text.toString();
  }

  /**
   * Tells whether a text contains this term, both compared in normalized form.
   *
   * @param text the text, may be {@code null}
   * @return {@code true} when the normalized text contains the term
   */
  public boolean isFoundIn(String text) {
    return normalize(text).contains(value);
  }
}
