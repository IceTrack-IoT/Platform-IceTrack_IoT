package pe.edu.upc.ice.track.platform.assets.domain.model.valueobjects;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;

import java.util.Map;

/**
 * The names a set of threshold change requests is shown with, resolved for a whole page at once.
 *
 * @param equipmentNames  unit names, by unit identifier
 * @param technicianNames technician full names, by technician profile identifier
 */
public record ThresholdChangeRequestDisplayDetails(
    Map<Long, String> equipmentNames, Map<Long, String> technicianNames) {

  /** Normalizes missing maps to empty, immutable ones. */
  public ThresholdChangeRequestDisplayDetails {
    equipmentNames = equipmentNames == null ? Map.of() : Map.copyOf(equipmentNames);
    technicianNames = technicianNames == null ? Map.of() : Map.copyOf(technicianNames);
  }

  /**
   * @param request the request
   * @return the name of its unit, or {@code null} when unknown
   */
  public String equipmentNameOf(ThresholdChangeRequest request) {
    return equipmentNames.get(request.getEquipmentId());
  }

  /**
   * @param request the request
   * @return the full name of the technician who made it, or {@code null} when unknown
   */
  public String technicianNameOf(ThresholdChangeRequest request) {
    return technicianNames.get(request.getTechnicianId());
  }
}
