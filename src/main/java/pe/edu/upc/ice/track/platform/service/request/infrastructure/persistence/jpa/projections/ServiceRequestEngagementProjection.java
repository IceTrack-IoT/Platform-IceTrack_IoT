package pe.edu.upc.ice.track.platform.service.request.infrastructure.persistence.jpa.projections;

import pe.edu.upc.ice.track.platform.service.request.domain.model.valueobjects.ServiceStatus;

import java.time.Instant;

/**
 * Closed projection of a {@code ServiceRequestPersistenceEntity} onto the columns that tell who a
 * technician worked for: the owner, the site, the status and when the request was raised.
 *
 * <p>Being closed, it lets Spring Data select those four columns alone, so neither the history nor
 * the intervention of the requests is loaded.</p>
 */
public interface ServiceRequestEngagementProjection {

  /** @return the identifier of the owner who created the request */
  Long getOwnerId();

  /** @return the identifier of the site the request was raised for */
  Long getSiteId();

  /** @return the status the request holds */
  ServiceStatus getStatus();

  /** @return when the request was raised */
  Instant getRequestedAt();
}
