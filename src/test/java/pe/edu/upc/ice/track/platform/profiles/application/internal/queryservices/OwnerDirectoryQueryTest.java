package pe.edu.upc.ice.track.platform.profiles.application.internal.queryservices;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalAssetsService;
import pe.edu.upc.ice.track.platform.profiles.application.internal.outboundservices.acl.ExternalServiceRequestService;
import pe.edu.upc.ice.track.platform.profiles.domain.model.aggregates.OwnerProfile;
import pe.edu.upc.ice.track.platform.profiles.domain.model.queries.GetOwnerDirectoryQuery;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.OwnerDirectoryEntry;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.ProfileSlice;
import pe.edu.upc.ice.track.platform.profiles.domain.model.readmodels.WorkedSite;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.PersonName;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.EmailAddress;
import pe.edu.upc.ice.track.platform.profiles.domain.model.valueobjects.SearchTerm;
import pe.edu.upc.ice.track.platform.profiles.domain.repositories.OwnerProfileRepository;
import pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects.UserId;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static pe.edu.upc.ice.track.platform.profiles.test.fixtures.ProfilesDomainFixtures.address;
import static pe.edu.upc.ice.track.platform.profiles.test.fixtures.ProfilesDomainFixtures.phone;
import static pe.edu.upc.ice.track.platform.profiles.test.fixtures.ProfilesDomainFixtures.ruc;

/**
 * Owner directory of {@link OwnerQueryServiceImpl}: the owners a technician worked with first, then the
 * others matching the search, across pages.
 */
@ExtendWith(MockitoExtension.class)
class OwnerDirectoryQueryTest {

  private static final Long TECHNICIAN_ID = 6L;
  private static final OwnerProfile RECENT = ownerNamed(21L, "Rosa", "Peña");
  private static final OwnerProfile EARLIER = ownerNamed(22L, "Luis", "Quispe");
  private static final OwnerProfile STRANGER = ownerNamed(23L, "Rosa", "Diaz");

  @Mock
  private OwnerProfileRepository ownerProfileRepository;
  @Mock
  private ExternalServiceRequestService externalServiceRequestService;
  @Mock
  private ExternalAssetsService externalAssetsService;

  @InjectMocks
  private OwnerQueryServiceImpl service;

  private static OwnerProfile ownerNamed(Long id, String firstName, String lastName) {
    return new OwnerProfile(id, new UserId(id + 100), new PersonName(firstName, lastName),
        new EmailAddress(firstName.toLowerCase() + id + "@example.com"), phone(), address(), ruc());
  }

  @BeforeEach
  void technicianWorkedForTwoOwners() {
    lenient().when(externalServiceRequestService.fetchEngagementsOfTechnician(TECHNICIAN_ID)).thenReturn(List.of(
        new ExternalServiceRequestService.Engagement(21L, 1, Instant.parse("2026-12-01T10:00:00Z"), true, List.of(31L)),
        new ExternalServiceRequestService.Engagement(22L, 3, Instant.parse("2026-11-01T10:00:00Z"), false, List.of(32L))));
    lenient().when(ownerProfileRepository.findByIds(List.of(21L, 22L))).thenReturn(List.of(EARLIER, RECENT));
    lenient().when(externalAssetsService.fetchWorkedSites(Map.of(31L, 21L, 32L, 22L))).thenReturn(Map.of(
        31L, new WorkedSite(31L, "Bodega Central", "Av. Arequipa 100, Lima", -12.1, -77.0),
        32L, new WorkedSite(32L, "Minimarket Sur", "Jr. Cusco 5, Surco", null, null)));
  }

  private static List<Long> idsOf(List<OwnerDirectoryEntry> entries) {
    return entries.stream().map(entry -> entry.profile().getUserProfileId()).toList();
  }

  @Test
  @DisplayName("handle(no search) -> only the owners worked with, most recent first, with their work; nobody else is read (AAA)")
  void withoutSearchOnlyWorkedWith() {
    // Act
    var page = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, null, false, 0, 20));

    // Assert
    assertThat(idsOf(page.content())).containsExactly(21L, 22L);
    assertThat(page.totalElements()).isEqualTo(2);
    var recent = page.content().get(0).relationship();
    assertThat(recent.active()).isTrue();
    assertThat(recent.sites()).extracting(WorkedSite::name).containsExactly("Bodega Central");
    assertThat(page.content().get(1).relationship().serviceRequestCount()).isEqualTo(3);
    verify(ownerProfileRepository, never()).findDirectoryPage(any(), any(), anyLong(), anyInt());
  }

  @Test
  @DisplayName("handle(search) -> worked-with owners matching by name or worked site, then the others, name only (AAA)")
  void searchAddsTheOthers() {
    // Arrange
    when(ownerProfileRepository.findDirectoryPage(eq(new SearchTerm("rosa")), eq(Set.of(21L, 22L)), eq(0L), eq(19)))
        .thenReturn(new ProfileSlice<>(List.of(STRANGER), 1));

    // Act
    var page = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("rosa"), false, 0, 20));

    // Assert
    assertThat(idsOf(page.content())).containsExactly(21L, 23L);
    assertThat(page.content().get(1).workedWith()).isFalse();
    assertThat(page.totalElements()).isEqualTo(2);
  }

  @Test
  @DisplayName("handle(search) -> a worked site is searched by name and address, ignoring accents (AAA)")
  void searchMatchesWorkedSites() {
    // Arrange
    when(ownerProfileRepository.findDirectoryPage(any(), any(), anyLong(), anyInt()))
        .thenReturn(new ProfileSlice<>(List.of(), 0));

    // Act & Assert
    assertThat(idsOf(service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("SURCO"), false, 0, 20))
        .content())).containsExactly(22L);
    assertThat(idsOf(service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("pena"), false, 0, 20))
        .content())).containsExactly(21L);
  }

  @Test
  @DisplayName("handle(worked_with only, search) -> the others are never read (AAA)")
  void workedWithOnly() {
    // Act
    var page = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("rosa"), true, 0, 20));

    // Assert
    assertThat(idsOf(page.content())).containsExactly(21L);
    verify(ownerProfileRepository, never()).findDirectoryPage(any(), any(), anyLong(), anyInt());
  }

  @Test
  @DisplayName("handle(second page) -> the other owners go on where the worked-with ones end (AAA)")
  void pagesSpanBothGroups() {
    // Arrange
    when(ownerProfileRepository.findDirectoryPage(any(), any(), eq(0L), eq(1)))
        .thenReturn(new ProfileSlice<>(List.of(STRANGER), 4));
    when(ownerProfileRepository.findDirectoryPage(any(), any(), eq(1L), eq(2)))
        .thenReturn(new ProfileSlice<>(List.of(STRANGER), 4));

    // Act
    var first = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("ro"), false, 0, 2));
    var second = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, new SearchTerm("ro"), false, 1, 2));

    // Assert: "ro" matches Rosa Peña among the worked-with owners, then four others
    assertThat(idsOf(first.content())).containsExactly(21L, 23L);
    assertThat(first.totalElements()).isEqualTo(5);
    assertThat(first.totalPages()).isEqualTo(3);
    assertThat(idsOf(second.content())).containsExactly(23L);
  }

  @Test
  @DisplayName("handle(technician that never worked) -> without search, an empty page (AAA)")
  void neverWorked() {
    // Arrange
    when(externalServiceRequestService.fetchEngagementsOfTechnician(TECHNICIAN_ID)).thenReturn(List.of());
    when(ownerProfileRepository.findByIds(List.of())).thenReturn(List.of());
    when(externalAssetsService.fetchWorkedSites(Map.of())).thenReturn(Map.of());

    // Act
    var page = service.handle(new GetOwnerDirectoryQuery(TECHNICIAN_ID, null, false, 0, 20));

    // Assert
    assertThat(page.content()).isEmpty();
    assertThat(page.totalPages()).isEqualTo(1);
  }
}
