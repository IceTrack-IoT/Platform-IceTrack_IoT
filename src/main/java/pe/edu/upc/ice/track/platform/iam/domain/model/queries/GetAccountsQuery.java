package pe.edu.upc.ice.track.platform.iam.domain.model.queries;

import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;

/**
 * Query for one page of the platform's accounts, for the administrator.
 *
 * @param role     restrict to accounts of this role; {@code null} for every role
 * @param disabled restrict to suspended ({@code true}) or active ({@code false}) accounts; {@code null}
 *                 for both
 * @param search   text matched, ignoring case, against the username, the name and the email address;
 *                 {@code null} or blank for none
 * @param page     zero-based page index
 * @param size     accounts per page, from 1 to 100
 */
public record GetAccountsQuery(Roles role, Boolean disabled, String search, int page, int size) {

  /** Validates the page. */
  public GetAccountsQuery {
    if (page < 0) {
      throw new IllegalArgumentException("Parameter 'page' must not be negative");
    }
    if (size < 1 || size > 100) {
      throw new IllegalArgumentException("Parameter 'size' must be between 1 and 100");
    }
  }
}
