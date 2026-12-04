package pe.edu.upc.ice.track.platform.notifications.application.commandservices;

import pe.edu.upc.ice.track.platform.notifications.domain.model.aggregates.Notification;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.CreateNotificationCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.DismissNotificationCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.MarkAllNotificationsAsReadCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.MarkNotificationAsReadCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.MarkNotificationsAsReadCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyAlertRaisedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyMaintenanceButtonLimitReachedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyMaintenanceWindowClosedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyMaintenanceWindowOpenedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyServiceRequestCanceledCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyServiceRequestRejectedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyTechnicianAssignedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyThresholdChangeRequestedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyThresholdChangeResolvedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.valueobjects.BulkReadResult;

import java.util.List;
import java.util.Optional;

/** Application service handling write operations on {@link Notification}. */
public interface NotificationCommandService {

  /**
   *  Creates a new notification and persists it in the system.
   * @param command The command to Create a Notification
   * @return The created notification with its generated identifier.
   */
  Notification handle(CreateNotificationCommand command);

  /**
   *  Notifies the owner of a unit that an alert was raised on it.
   * @param command The command describing the raised alert
   * @return The created notification, or empty when no owner could be resolved for the unit
   */
  Optional<Notification> handle(NotifyAlertRaisedCommand command);

  /**
   *  Notifies a technician of a service request assigned to it, and the technician it replaced, if any.
   * @param command The command describing the assignment
   * @return The notifications created, the new technician's first
   */
  List<Notification> handle(NotifyTechnicianAssignedCommand command);

  /**
   *  Notifies an owner that the technician assigned to one of its requests rejected it.
   * @param command The command describing the rejection
   * @return The created notification
   */
  Notification handle(NotifyServiceRequestRejectedCommand command);

  /**
   *  Notifies the technician assigned to a request that its owner canceled it.
   * @param command The command describing the cancellation
   * @return The created notification
   */
  Notification handle(NotifyServiceRequestCanceledCommand command);

  /**
   *  Notifies the owner of a unit that a maintenance window opened on it; an unlinked window is
   *  notified as a warning.
   * @param command The command describing the window
   * @return The created notification, or empty when no owner could be resolved for the unit
   */
  Optional<Notification> handle(NotifyMaintenanceWindowOpenedCommand command);

  /**
   *  Notifies the owner of a unit that a maintenance window on it closed.
   * @param command The command describing the window
   * @return The created notification, or empty when no owner could be resolved for the unit
   */
  Optional<Notification> handle(NotifyMaintenanceWindowClosedCommand command);

  /**
   *  Notifies the owner of a unit that its hardware button was pressed past the daily allowance of
   *  button maintenance windows, sent as a warning.
   * @param command The command describing the rejected press
   * @return The created notification, or empty when no owner could be resolved for the unit
   */
  Optional<Notification> handle(NotifyMaintenanceButtonLimitReachedCommand command);

  /**
   *  Notifies the owner of a unit that a technician proposed changing its threshold.
   * @param command The command describing the proposal
   * @return The created notification, or empty when no owner could be resolved for the unit
   */
  Optional<Notification> handle(NotifyThresholdChangeRequestedCommand command);

  /**
   *  Notifies a technician that its threshold change proposal was resolved by the owner.
   * @param command The command describing the resolution
   * @return The created notification
   */
  Notification handle(NotifyThresholdChangeResolvedCommand command);

  /**
   *  Marks a notification as read and updates its state in the system.
   * @param command The command to mark a notification as read
   * @return  An {@code Optional} containing the updated notification if found, or empty if not found.
   */
  Optional<Notification> handle(MarkNotificationAsReadCommand command);

  /**
   *  Dismisses a notification and removes it from the recipient's active inbox.
   * @param command The command to dismiss a notification
   * @return  An {@code Optional} containing the dismissed notification if found, or empty if not found.
   */
  Optional<Notification> handle(DismissNotificationCommand command);

  /**
   *  Marks every active, unread notification of the recipient that matches the filter as read.
   * @param command The command naming the recipient and the filter
   * @return how many notifications changed, and the recipient's unread count afterward
   */
  BulkReadResult handle(MarkAllNotificationsAsReadCommand command);

  /**
   *  Marks the listed notifications of the recipient as read, skipping any identifier that is not
   *  addressed to it or names a notification already read or dismissed.
   * @param command The command naming the recipient and the notifications
   * @return how many notifications changed, and the recipient's unread count afterward
   */
  BulkReadResult handle(MarkNotificationsAsReadCommand command);
}
