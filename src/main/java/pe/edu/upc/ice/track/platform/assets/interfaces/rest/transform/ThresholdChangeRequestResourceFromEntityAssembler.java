package pe.edu.upc.ice.track.platform.assets.interfaces.rest.transform;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestDisplayDetails;
import pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects.ThresholdChangeRequestPage;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.PagedThresholdChangeRequestResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ThresholdChangeRequestResource;
import pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources.ThresholdChangeRequestStatusResource;

/**
 * Assembler that converts threshold change requests into their REST resources.
 */
public final class ThresholdChangeRequestResourceFromEntityAssembler {

  private ThresholdChangeRequestResourceFromEntityAssembler() {
  }

  /**
   * Converts one request.
   *
   * @param request the request
   * @param details the names it is shown with
   * @return the resource
   */
  public static ThresholdChangeRequestResource toResourceFromEntity(
      ThresholdChangeRequest request, ThresholdChangeRequestDisplayDetails details) {
    return new ThresholdChangeRequestResource(
        request.getId(),
        request.getEquipmentId(),
        details.equipmentNameOf(request),
        request.getTechnicianId(),
        details.technicianNameOf(request),
        request.getServiceRequestId(),
        request.getPreviousThreshold().minCelsius(),
        request.getPreviousThreshold().maxCelsius(),
        request.getProposedThreshold().minCelsius(),
        request.getProposedThreshold().maxCelsius(),
        request.getReason(),
        ThresholdChangeRequestStatusResource.fromDomain(request.getStatus()),
        request.getRequestedAt(),
        request.getResolvedAt(),
        request.getRejectionReason());
  }

  /**
   * Converts one page of requests.
   *
   * @param page    the page
   * @param details the names its requests are shown with
   * @return the paged resource
   */
  public static PagedThresholdChangeRequestResource toPagedResourceFromPage(
      ThresholdChangeRequestPage page, ThresholdChangeRequestDisplayDetails details) {
    return new PagedThresholdChangeRequestResource(
        page.content().stream().map(request -> toResourceFromEntity(request, details)).toList(),
        page.page(),
        page.size(),
        page.totalElements(),
        page.totalPages());
  }
}
