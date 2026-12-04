package pe.edu.upc.ice.track.platform.notifications.infrastructure.assets.events;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import pe.edu.upc.ice.track.platform.assets.interfaces.events.ThresholdChangeRequestResolvedIntegrationEvent;
import pe.edu.upc.ice.track.platform.assets.interfaces.events.ThresholdChangeRequestedIntegrationEvent;
import pe.edu.upc.ice.track.platform.notifications.application.commandservices.NotificationCommandService;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyThresholdChangeRequestedCommand;
import pe.edu.upc.ice.track.platform.notifications.domain.model.commands.NotifyThresholdChangeResolvedCommand;

/**
 * Inbound infrastructure adapter that subscribes to the threshold change integration events of Asset
 * Management and notifies the parties.
 *
 * <p>The events are delivered by the transactional outbox, after the change committed, and this adapter
 * runs inside the delivery's transaction: when it fails, the notification is rolled back and the event is
 * delivered again later.</p>
 */
@Component
public class ThresholdChangeNotificationEventListener {

  /** Outcome the technician chose itself, so nobody is told. */
  private static final String CANCELED = "CANCELED";

  private final NotificationCommandService notificationCommandService;

  /**
   * Creates the listener.
   *
   * @param notificationCommandService the notification command service
   */
  public ThresholdChangeNotificationEventListener(NotificationCommandService notificationCommandService) {
    this.notificationCommandService = notificationCommandService;
  }

  /**
   * Notifies the owner of the unit of a new proposal.
   *
   * @param event the integration event delivered from the outbox
   */
  @EventListener
  public void on(ThresholdChangeRequestedIntegrationEvent event) {
    notificationCommandService.handle(new NotifyThresholdChangeRequestedCommand(
        event.thresholdChangeRequestId(),
        event.equipmentId(),
        event.technicianId(),
        event.minCelsius(),
        event.maxCelsius(),
        event.reason()));
  }

  /**
   * Notifies the technician of the owner's decision; a proposal the technician canceled notifies nobody.
   *
   * @param event the integration event delivered from the outbox
   */
  @EventListener
  public void on(ThresholdChangeRequestResolvedIntegrationEvent event) {
    if (CANCELED.equals(event.outcome())) {
      return;
    }
    notificationCommandService.handle(new NotifyThresholdChangeResolvedCommand(
        event.thresholdChangeRequestId(),
        event.equipmentId(),
        event.technicianId(),
        event.minCelsius(),
        event.maxCelsius(),
        NotifyThresholdChangeResolvedCommand.Outcome.valueOf(event.outcome()),
        event.rejectionReason()));
  }
}
