package pe.edu.upc.ice.track.platform.profiles.interfaces.acl;

/**
 * Who holds a platform account, as published by {@link ProfilesContextFacade#fetchAccountHolders}.
 *
 * @param fullName the name on the account's profile
 * @param email    the email address on the account's profile
 */
public record AccountHolder(String fullName, String email) {
}
