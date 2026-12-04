package pe.edu.upc.ice.track.platform.profiles.application.internal.queryservices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.TechnicianProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetPublicTechnicianDirectoryQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetTechniciansWhoServedOwnerQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.ProfileSlice;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.TechnicianMetrics;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.TechnicianDirectoryCriteria;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.TechnicianDirectorySort;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.TechnicianMetricsRepository;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.TechnicianProfileRepository;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.edu.upc.ice.track.platform.profiles.test.fixtures.ProfilesDomainFixtures.technicianNamed;

/**
 * Directory listing of {@link TechnicianQueryServiceImpl}: what it asks the repository, and how it marks
 * and completes the page. Searching, filtering, ordering and paging in the database are covered by
 * {@code ProfileDirectoryFlowTest}.
 */
@ExtendWith(MockitoExtension.class)
class TechnicianDirectoryQueryTest {

  private static final Long CALLER_OWNER_ID = 50L;
  private static final TechnicianProfile ANA = technicianNamed(1L, 11L, "Ana", "Torres", "Refrigeration");
  private static final TechnicianProfile BETO = technicianNamed(2L, 12L, "Beto", "Alvarez", "HVAC");

  @Mock
  private TechnicianProfileRepository technicianProfileRepository;
  @Mock
  private TechnicianMetricsRepository technicianMetricsRepository;
  @Mock
  private ExternalServiceRequestService externalServiceRequestService;

  @InjectMocks
  private TechnicianQueryServiceImpl service;

  private TechnicianDirectoryCriteria criteriaOf(GetPublicTechnicianDirectoryQuery query, long offset, int limit) {
    var criteria = ArgumentCaptor.forClass(TechnicianDirectoryCriteria.class);
    verify(technicianProfileRepository).findDirectoryPage(criteria.capture(), eq(offset), eq(limit));
    return criteria.getValue();
  }

  @Test
  @DisplayName("handle(directory) -> the filters reach the repository, with the search normalized and the page as an offset (AAA)")
  void criteriaReachTheRepository() {
    // Arrange
    var query = new GetPublicTechnicianDirectoryQuery(
        " Peña ", "HVAC", 4.0, TechnicianDirectorySort.RATING, 2, 10);
    when(technicianProfileRepository.findDirectoryPage(any(), anyLong(), anyInt()))
        .thenReturn(new ProfileSlice<>(List.of(), 0));

    // Act
    service.handle(query);

    // Assert
    var criteria = criteriaOf(query, 20L, 10);
    assertThat(criteria.search().value()).isEqualTo("pena");
    assertThat(criteria.speciality()).isEqualTo("HVAC");
    assertThat(criteria.minRating()).isEqualTo(4.0);
    assertThat(criteria.sort()).isEqualTo(TechnicianDirectorySort.RATING);
    assertThat(criteria.onlyTechnicianIds()).isNull();
    verifyNoInteractions(externalServiceRequestService, technicianMetricsRepository);
  }

  @Test
  @DisplayName("handle(directory, served_me) -> only the technicians that served the caller are asked for (AAA)")
  void servedMeRestrictsTheIdentifiers() {
    // Arrange
    var query = new GetPublicTechnicianDirectoryQuery(null, null, null, null, 0, 20, CALLER_OWNER_ID, true);
    when(externalServiceRequestService.fetchTechnicianIdsWhoServed(CALLER_OWNER_ID)).thenReturn(Set.of(2L));
    when(technicianProfileRepository.findDirectoryPage(any(), anyLong(), anyInt()))
        .thenReturn(new ProfileSlice<>(List.of(BETO), 1));
    when(technicianMetricsRepository.findByTechnicianProfileIds(List.of(2L))).thenReturn(List.of());

    // Act
    var page = service.handle(query);

    // Assert
    assertThat(criteriaOf(query, 0L, 20).onlyTechnicianIds()).containsExactly(2L);
    assertThat(page.content()).singleElement().satisfies(entry -> assertThat(entry.servedCaller()).isTrue());
  }

  @Test
  @DisplayName("handle(directory, read by an owner) -> every technician is kept, and those that served it are marked (AAA)")
  void entriesAreMarkedAndCarryMetrics() {
    // Arrange
    var query = new GetPublicTechnicianDirectoryQuery(null, null, null, null, 0, 20, CALLER_OWNER_ID, false);
    when(externalServiceRequestService.fetchTechnicianIdsWhoServed(CALLER_OWNER_ID)).thenReturn(Set.of(1L));
    when(technicianProfileRepository.findDirectoryPage(any(), anyLong(), anyInt()))
        .thenReturn(new ProfileSlice<>(List.of(ANA, BETO), 7));
    when(technicianMetricsRepository.findByTechnicianProfileIds(List.of(1L, 2L)))
        .thenReturn(List.of(new TechnicianMetrics(1L, 5, 8.0, 2, null)));

    // Act
    var page = service.handle(query);

    // Assert
    assertThat(criteriaOf(query, 0L, 20).onlyTechnicianIds()).isNull();
    assertThat(page.content()).extracting(entry -> entry.servedCaller()).containsExactly(true, false);
    assertThat(page.content().get(0).completedServices()).isEqualTo(5);
    assertThat(page.content().get(0).averageRating()).isEqualTo(4.0);
    assertThat(page.content().get(1).findMetrics()).isEmpty();
    assertThat(page.totalElements()).isEqualTo(7);
    assertThat(page.totalPages()).isEqualTo(1);
  }

  @Test
  @DisplayName("handle(directory) with no match -> empty page with one total page, no metrics read (AAA)")
  void noTechnicians() {
    // Arrange
    when(technicianProfileRepository.findDirectoryPage(any(), anyLong(), anyInt()))
        .thenReturn(new ProfileSlice<>(List.of(), 0));

    // Act
    var page = service.handle(new GetPublicTechnicianDirectoryQuery(null, null, null, null, 0, 10));

    // Assert
    assertThat(page.content()).isEmpty();
    assertThat(page.totalPages()).isEqualTo(1);
    verify(technicianMetricsRepository, never()).findByTechnicianProfileIds(any());
  }

  @Test
  @DisplayName("handle(technicians who served owner) -> asks Service Request Management; none without an owner (AAA)")
  void techniciansWhoServed() {
    // Arrange
    when(externalServiceRequestService.fetchTechnicianIdsWhoServed(CALLER_OWNER_ID)).thenReturn(Set.of(1L, 2L));

    // Act & Assert
    assertThat(service.handle(new GetTechniciansWhoServedOwnerQuery(CALLER_OWNER_ID))).containsExactlyInAnyOrder(1L, 2L);
    assertThat(service.handle(new GetTechniciansWhoServedOwnerQuery(null))).isEmpty();
  }
}
