package pe.edu.upc.ice.track.platform.iam.domain.model.commands;

/**
 * Command through which the administrator suspends an account or lifts its suspension.
 *
 * @param userId   the account
 * @param disabled {@code true} to suspend it
 */
public record ChangeAccountStatusCommand(Long userId, boolean disabled) {
}
