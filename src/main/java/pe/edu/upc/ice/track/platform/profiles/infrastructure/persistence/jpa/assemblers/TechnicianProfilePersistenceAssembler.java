package pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.assemblers;

import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.TechnicianProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.Speciality;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.TechnicianProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.UserId;

/**
 * Static assembler between technician profile domain and persistence representations.
 */
public final class TechnicianProfilePersistenceAssembler {

  private TechnicianProfilePersistenceAssembler() {
  }

  public static TechnicianProfile toDomainFromPersistence(TechnicianProfilePersistenceEntity entity) {
    if (entity == null) return null;
    var technician = new TechnicianProfile(
        entity.getId(),
        new UserId(entity.getUserId()),
        ProfilePersistenceAssembler.toPersonName(entity),
        entity.getEmailAddress(),
        ProfilePersistenceAssembler.toPhone(entity),
        ProfilePersistenceAssembler.toStreetAddress(entity),
        new Speciality(entity.getSpeciality()),
        entity.getCertificationNumber());
    technician.restoreVersion(entity.getVersion());
    return technician;
  }

  public static TechnicianProfilePersistenceEntity toPersistenceFromDomain(TechnicianProfile technician) {
    if (technician == null) return null;
    var entity = new TechnicianProfilePersistenceEntity();
    ProfilePersistenceAssembler.copySharedAttributes(technician, entity);
    entity.setSpeciality(technician.getSpeciality().name());
    entity.setCertificationNumber(technician.getCertificationNumber());
    entity.setSearchText(searchTextOf(technician));
    return entity;
  }

  /**
   * @param technician the technician profile
   * @return what the technician directory searches: the name, the speciality and the certification
   *         number, normalized, in that order so the text also sorts by name
   */
  public static String searchTextOf(TechnicianProfile technician) {
    return SearchTerm.searchableTextOf(
        technician.getFullName().getFullName(),
        technician.getSpeciality().name(),
        technician.getCertificationNumber());
  }
}
