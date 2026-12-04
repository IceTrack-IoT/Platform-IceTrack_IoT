package pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.adapters;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.assemblers.OwnerProfilePersistenceAssembler;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.assemblers.TechnicianProfilePersistenceAssembler;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.OwnerProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.ProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.TechnicianProfilePersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.repositories.ProfilePersistenceRepository;

/**
 * Fills in the searchable text of the profiles stored before the {@code search_text} column existed.
 *
 * <p>The schema is updated by Hibernate, with no migration tool, so the column arrives empty on a
 * database that already holds profiles, and the directories would not find them. Once the application
 * is ready, every profile still without it gets the text its next save would write. The version is
 * left alone, since the profile itself does not change. Once every row is filled in, this reads
 * nothing.</p>
 */
@Component
@Slf4j
public class ProfileSearchTextBackfill {

  private final ProfilePersistenceRepository profilePersistenceRepository;

  /**
   * Constructor
   *
   * @param profilePersistenceRepository the repository of every profile, whatever its role
   */
  public ProfileSearchTextBackfill(ProfilePersistenceRepository profilePersistenceRepository) {
    this.profilePersistenceRepository = profilePersistenceRepository;
  }

  /**
   * @param event Spring Boot readiness event
   */
  @EventListener
  @Transactional
  public void on(ApplicationReadyEvent event) {
    var profiles = profilePersistenceRepository.findBySearchTextIsNull();
    if (profiles.isEmpty()) {
      return;
    }
    var filled = 0;
    for (var profile : profiles) {
      var searchText = searchTextOf(profile);
      if (searchText != null) {
        filled += profilePersistenceRepository.updateSearchText(profile.getId(), searchText);
      }
    }
    log.info("Filled in the searchable text of {} profiles", filled);
  }

  private static String searchTextOf(ProfilePersistenceEntity profile) {
    return switch (profile) {
      case OwnerProfilePersistenceEntity owner ->
          OwnerProfilePersistenceAssembler.searchTextOf(OwnerProfilePersistenceAssembler.toDomainFromPersistence(owner));
      case TechnicianProfilePersistenceEntity technician -> TechnicianProfilePersistenceAssembler.searchTextOf(
          TechnicianProfilePersistenceAssembler.toDomainFromPersistence(technician));
      default -> null;
    };
  }
}
