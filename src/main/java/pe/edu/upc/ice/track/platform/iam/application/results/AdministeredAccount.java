package pe.edu.upc.ice.track.platform.iam.application.results;

import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;

/**
 * An account as the administrator sees it: the account and the person behind it.
 *
 * @param user     the account
 * @param fullName the name on its profile; {@code null} without a profile
 * @param email    the email address on its profile; {@code null} without a profile
 */
public record AdministeredAccount(User user, String fullName, String email) {
}
