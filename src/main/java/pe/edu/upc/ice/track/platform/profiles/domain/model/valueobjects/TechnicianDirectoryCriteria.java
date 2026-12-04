package pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects;

import java.util.Set;

/**
 * What a read of the technician directory keeps and in which order, as the repository applies it.
 *
 * @param search            term matched against the name, the speciality and the certification number;
 *                          {@code null} keeps every technician
 * @param speciality        keep only technicians of exactly this speciality, whatever its case;
 *                          {@code null} keeps every speciality
 * @param minRating         keep only technicians rated at least this much, which leaves out those not
 *                          rated yet; {@code null} keeps every rating
 * @param onlyTechnicianIds keep only the technicians carrying these identifiers; {@code null} keeps
 *                          every technician, an empty set none
 * @param sort              order of the directory; {@code null} is read as {@link TechnicianDirectorySort#NAME}
 */
public record TechnicianDirectoryCriteria(
    SearchTerm search,
    String speciality,
    Double minRating,
    Set<Long> onlyTechnicianIds,
    TechnicianDirectorySort sort) {

  /**
   * Copies the identifiers and defaults the order.
   */
  public TechnicianDirectoryCriteria {
    onlyTechnicianIds = onlyTechnicianIds == null ? null : Set.copyOf(onlyTechnicianIds);
    sort = sort == null ? TechnicianDirectorySort.NAME : sort;
  }
}
