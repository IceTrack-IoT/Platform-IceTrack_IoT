package pe.edu.upc.ice.track.platform.assets.application.internal.eventhandlers;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestResolvedEvent;
import pe.edu.upc.ice.track.platform.assets.domain.model.events.ThresholdChangeRequestedEvent;
import pe.edu.upc.ice.track.platform.assets.interfaces.events.ThresholdChangeRequestResolvedIntegrationEvent;
import pe.edu.upc.ice.track.platform.assets.interfaces.events.ThresholdChangeRequestedIntegrationEvent;
import pe.edu.upc.ice.track.platform.shared.application.outbox.IntegrationEventOutbox;

/**
 * Internal application-layer handler translating the threshold change request domain events into
 * integration events stored in the transactional outbox.
 *
 * <p>Runs synchronously, inside the transaction that saved the request, so each integration event is
 * stored if and only if its change commits.</p>
 */
@Service
public class ThresholdChangeRequestOutboxEventHandler {

  private static final String THRESHOLD_CHANGE_REQUEST = "ThresholdChangeRequest";

  private final IntegrationEventOutbox outbox;

  /**
   * Creates the handler.
   *
   * @param outbox the transactional outbox
   */
  public ThresholdChangeRequestOutboxEventHandler(IntegrationEventOutbox outbox) {
    this.outbox = outbox;
  }

  /**
   * @param event the internal proposal event
   */
  @EventListener
  public void on(ThresholdChangeRequestedEvent event) {
    outbox.append(THRESHOLD_CHANGE_REQUEST, event.thresholdChangeRequestId(),
        new ThresholdChangeRequestedIntegrationEvent(
            event.thresholdChangeRequestId(),
            event.equipmentId(),
            event.technicianId(),
            event.serviceRequestId(),
            event.minCelsius(),
            event.maxCelsius(),
            event.reason(),
            event.requestedAt()));
  }

  /**
   * @param event the internal resolution event
   */
  @EventListener
  public void on(ThresholdChangeRequestResolvedEvent event) {
    outbox.append(THRESHOLD_CHANGE_REQUEST, event.thresholdChangeRequestId(),
        new ThresholdChangeRequestResolvedIntegrationEvent(
            event.thresholdChangeRequestId(),
            event.equipmentId(),
            event.technicianId(),
            event.serviceRequestId(),
            event.minCelsius(),
            event.maxCelsius(),
            event.outcome().name(),
            event.rejectionReason(),
            event.resolvedAt()));
  }
}
