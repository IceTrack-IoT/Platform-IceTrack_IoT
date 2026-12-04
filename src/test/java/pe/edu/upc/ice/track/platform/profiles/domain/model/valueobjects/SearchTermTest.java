package pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchTermTest {

  @Test
  @DisplayName("normalize(text) -> lower case, no diacritics, single spaces, stripped (AAA)")
  void normalizes() {
    // Act & Assert
    assertThat(SearchTerm.normalize("  José  PEÑA\tÜrsula ")).isEqualTo("jose pena ursula");
    assertThat(SearchTerm.normalize(null)).isEmpty();
  }

  @Test
  @DisplayName("new SearchTerm(text) -> keeps the normalized value; isFoundIn ignores case and accents (AAA)")
  void matchesIgnoringCaseAndAccents() {
    // Act
    var term = new SearchTerm(" Pena ");

    // Assert
    assertThat(term.value()).isEqualTo("pena");
    assertThat(term.isFoundIn("Rosa Peña")).isTrue();
    assertThat(new SearchTerm("PEÑA").isFoundIn("rosa pena")).isTrue();
    assertThat(term.isFoundIn("Rosa Diaz")).isFalse();
    assertThat(term.isFoundIn(null)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"a", " b ", ""})
  @DisplayName("new SearchTerm(fewer than 2 characters once stripped) -> IllegalArgumentException (AAA)")
  void refusesShortTerms(String text) {
    // Act & Assert
    assertThatThrownBy(() -> new SearchTerm(text))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Parameter 'search' must hold between 2 and 100 characters");
  }

  @Test
  @DisplayName("new SearchTerm(100 or 101 characters) -> accepted, refused (AAA)")
  void lengthLimits() {
    // Act & Assert
    assertThat(new SearchTerm("a".repeat(100)).value()).hasSize(100);
    assertThatThrownBy(() -> new SearchTerm("a".repeat(101))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  @DisplayName("ofNullable(blank) -> null; searchableTextOf(fields) -> normalized fields joined, nulls skipped (AAA)")
  void optionalTermsAndSearchableText() {
    // Act & Assert
    assertThat(SearchTerm.ofNullable("  ")).isNull();
    assertThat(SearchTerm.ofNullable(null)).isNull();
    assertThat(SearchTerm.searchableTextOf("Ána Torres", null, "Refrigeración", "CERT-01"))
        .isEqualTo("ana torres refrigeracion cert-01");
  }
}
