package pe.edu.upc.ice.track.platform.profiles.interfaces.rest;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import pe.edu.upc.ice.track.platform.assets.domain.repositories.SiteRepository;
import pe.edu.upc.ice.track.platform.assets.test.fixtures.AssetsDomainFixtures;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.adapters.ProfileSearchTextBackfill;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.entities.TechnicianMetricsProjectionPersistenceEntity;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.repositories.ProfilePersistenceRepository;
import pe.edu.upc.ice.track.platform.profiles.infrastructure.persistence.jpa.repositories.TechnicianMetricsProjectionPersistenceRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the technician and owner directories over HTTP, from the security filters to the database:
 * search without case nor accents, filters, orders, paging, and what each caller may see of the
 * other role.
 */
@SpringBootTest
@ActiveProfiles("test")
class ProfileDirectoryFlowTest {

  private static final String PASSWORD = "SecurePass123!";
  private static final String TECHNICIANS = "/api/v1/profiles/technicians/public";
  private static final String OWNERS = "/api/v1/profiles/owners";
  private static final AtomicLong RUC = new AtomicLong(20200000000L);

  @Autowired
  private WebApplicationContext context;
  @Autowired
  @Qualifier("springSecurityFilterChain")
  private Filter securityFilter;
  @Autowired
  private SiteRepository siteRepository;
  @Autowired
  private TechnicianMetricsProjectionPersistenceRepository metricsRepository;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private ProfilePersistenceRepository profileRepository;
  @Autowired
  private ProfileSearchTextBackfill searchTextBackfill;
  @Autowired
  private TransactionTemplate transactionTemplate;

  private MockMvc mockMvc;
  /** Letters no other account holds, so a search for them only finds this test's accounts. */
  private String tag;

  /** An account with its profile and a bearer token. */
  private record Account(String token, long profileId, String certification) {
  }

  /** Status and body of an answer. */
  private record Answer(int status, JsonNode body) {
  }

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
    tag = letters();
  }

  @Test
  @DisplayName("technician directory -> searched without case nor accents, filtered, ordered and paged in the database")
  void technicianDirectory() {
    var owner = owner("Olga Owner");
    var ana = technician("Ana Peña " + tag, "Refrigeration");
    var beto = technician("Beto Alvarez " + tag, "HVAC");
    var carla = technician("carla Ruiz " + tag, "Refrigeration");
    metrics(ana, 12, 8.0, 2);
    metrics(beto, 10, 5.0, 1);

    assertThat(ids(technicians(owner, "search=" + tag))).containsExactly(ana.profileId(), beto.profileId(), carla.profileId());
    assertThat(ids(technicians(owner, "search=" + tag + "&sort=rating")))
        .containsExactly(beto.profileId(), ana.profileId(), carla.profileId());
    assertThat(ids(technicians(owner, "search=" + tag + "&sort=completed_services")))
        .containsExactly(ana.profileId(), beto.profileId(), carla.profileId());
    assertThat(ids(technicians(owner, "search=" + encode("PENA " + tag)))).containsExactly(ana.profileId());
    assertThat(ids(technicians(owner, "search=" + encode("peña " + tag)))).containsExactly(ana.profileId());
    assertThat(ids(technicians(owner, "search=" + ana.certification().toLowerCase()))).containsExactly(ana.profileId());
    assertThat(ids(technicians(owner, "search=" + tag + "&speciality=hvac"))).containsExactly(beto.profileId());
    assertThat(ids(technicians(owner, "search=" + tag + "&min_rating=4"))).containsExactly(ana.profileId(), beto.profileId());
    assertThat(ids(technicians(owner, "search=" + tag + "&min_rating=4.5"))).containsExactly(beto.profileId());

    var secondPage = technicians(owner, "search=" + tag + "&size=2&page=1");
    assertThat(ids(secondPage)).containsExactly(carla.profileId());
    assertThat(secondPage.path("total_elements").asLong()).isEqualTo(3);
    assertThat(secondPage.path("total_pages").asInt()).isEqualTo(2);

    var first = technicians(owner, "search=" + tag).path("content").path(0);
    assertThat(first.path("average_rating").asDouble()).isEqualTo(4.0);
    assertThat(first.has("email")).isFalse();
    assertThat(first.has("phone")).isFalse();
  }

  @Test
  @DisplayName("technician directory -> served_me keeps the technicians that completed a request of the caller")
  void servedMe() {
    var owner = owner("Olga Owner");
    var ana = technician("Ana Peña " + tag, "Refrigeration");
    var carla = technician("carla Ruiz " + tag, "Refrigeration");
    var site = site(owner, "Sede " + tag);
    complete(order(owner, carla, unit(owner, site)), carla);

    var served = technicians(owner, "search=" + tag + "&served_me=true");
    assertThat(ids(served)).containsExactly(carla.profileId());
    assertThat(served.path("content").path(0).path("served_me").asBoolean()).isTrue();
    var all = technicians(owner, "search=" + tag);
    assertThat(ids(all)).containsExactly(ana.profileId(), carla.profileId());
    assertThat(all.path("content").path(0).path("served_me").asBoolean()).isFalse();
    assertThat(call(owner, HttpMethod.GET, "/api/v1/profiles/technicians/" + carla.profileId() + "/public", null)
        .body().path("served_me").asBoolean()).isTrue();
  }

  @Test
  @DisplayName("owner directory -> worked-with owners first with contact and sites, the others by name with the name only")
  void ownerDirectory() {
    var technician = technician("Tomas Tecnico " + tag, "Refrigeration");
    var completed = owner("Rosa " + tag);
    var active = owner("Luis " + tag);
    var stranger = owner("Marta " + tag);
    var canceled = owner("Nora " + tag);
    complete(order(completed, technician, unit(completed, site(completed, "Bodega " + tag))), technician);
    var activeOrder = order(active, technician, unit(active, site(active, "Minimarket")));
    assertThat(call(technician, HttpMethod.PUT, "/api/v1/service-requests/" + activeOrder + "/accept", null).status())
        .isEqualTo(200);
    site(stranger, "Almacen " + tag);
    var canceledOrder = order(canceled, technician, unit(canceled, site(canceled, "Kiosko")));
    assertThat(call(canceled, HttpMethod.PUT, "/api/v1/service-requests/" + canceledOrder + "/cancel",
        "{\"reason\": \"No longer needed\"}").status()).isEqualTo(200);

    var workedWith = owners(technician, "");
    assertThat(ids(workedWith, "owner_id")).containsExactly(active.profileId(), completed.profileId());
    var activeEntry = workedWith.path("content").path(0);
    assertThat(activeEntry.path("has_active_service_request").asBoolean()).isTrue();
    var completedEntry = workedWith.path("content").path(1);
    assertThat(completedEntry.path("worked_with").asBoolean()).isTrue();
    assertThat(completedEntry.path("email").asString()).contains("@example.com");
    assertThat(completedEntry.path("phone").asString()).isNotBlank();
    assertThat(completedEntry.path("has_active_service_request").asBoolean()).isFalse();
    assertThat(completedEntry.path("service_requests_count").asLong()).isEqualTo(1);
    assertThat(completedEntry.path("sites").path(0).path("name").asString()).isEqualTo("Bodega " + tag);
    assertThat(completedEntry.has("address")).isFalse();
    assertThat(completedEntry.has("ruc")).isFalse();

    var searched = owners(technician, "search=" + tag);
    assertThat(ids(searched, "owner_id"))
        .containsExactly(active.profileId(), completed.profileId(), stranger.profileId(), canceled.profileId());
    var strangerEntry = searched.path("content").path(2);
    assertThat(strangerEntry.path("worked_with").asBoolean()).isFalse();
    assertAbsent(strangerEntry.path("email"));
    assertAbsent(strangerEntry.path("phone"));
    assertThat(strangerEntry.path("sites").size()).isZero();

    assertThat(ids(owners(technician, "search=" + encode("BODEGA " + tag)), "owner_id")).containsExactly(completed.profileId());
    assertThat(owners(technician, "search=" + encode("almacen " + tag)).path("total_elements").asLong()).isZero();
    assertThat(ids(owners(technician, "search=" + tag + "&worked_with=true"), "owner_id"))
        .containsExactly(active.profileId(), completed.profileId());
    var lastPage = owners(technician, "search=" + tag + "&size=3&page=1");
    assertThat(ids(lastPage, "owner_id")).containsExactly(canceled.profileId());
    assertThat(lastPage.path("total_elements").asLong()).isEqualTo(4);
  }

  @Test
  @DisplayName("owner profile -> a technician keeps the contact of an owner it completed a request for, and sees the name only of the rest")
  void ownerProfileVisibility() {
    var technician = technician("Tomas Tecnico " + tag, "Refrigeration");
    var completed = owner("Rosa " + tag);
    var stranger = owner("Marta " + tag);
    complete(order(completed, technician, unit(completed, site(completed, "Bodega " + tag))), technician);

    var served = call(technician, HttpMethod.GET, OWNERS + "/" + completed.profileId(), null);
    assertThat(served.status()).isEqualTo(200);
    assertThat(served.body().path("email").asString()).contains("@example.com");
    assertAbsent(served.body().path("address"));
    assertAbsent(served.body().path("ruc"));
    var unknown = call(technician, HttpMethod.GET, OWNERS + "/" + stranger.profileId(), null);
    assertThat(unknown.status()).isEqualTo(200);
    assertThat(unknown.body().path("full_name").asString()).isEqualTo("Marta " + tag);
    assertAbsent(unknown.body().path("email"));
    assertAbsent(unknown.body().path("phone"));
    assertThat(call(completed, HttpMethod.GET, OWNERS + "/" + stranger.profileId(), null).status()).isEqualTo(404);
  }

  @Test
  @DisplayName("a profile stored before search_text existed is found once the start-up backfill ran, its version untouched")
  void backfill() {
    var owner = owner("Olga Owner");
    var ana = technician("Ana Peña " + tag, "Refrigeration");
    var versionBefore = call(owner, HttpMethod.GET, OWNERS + "/me", null).body().path("version").asLong();
    transactionTemplate.executeWithoutResult(status -> {
      profileRepository.updateSearchText(ana.profileId(), null);
      profileRepository.updateSearchText(owner.profileId(), null);
    });
    assertThat(technicians(owner, "search=" + tag).path("total_elements").asLong()).isZero();

    searchTextBackfill.on(null);

    assertThat(ids(technicians(owner, "search=" + encode("pena " + tag)))).containsExactly(ana.profileId());
    assertThat(call(owner, HttpMethod.GET, OWNERS + "/me", null).body().path("version").asLong()).isEqualTo(versionBefore);
  }

  @Test
  @DisplayName("directories -> each for its role only, searches of 2 to 100 characters, 60 reads a minute")
  void limits() {
    var owner = owner("Olga Owner");
    var technician = technician("Tomas Tecnico " + tag, "Refrigeration");

    assertThat(call(technician, HttpMethod.GET, TECHNICIANS, null).status()).isEqualTo(403);
    assertThat(call(owner, HttpMethod.GET, OWNERS + "/directory", null).status()).isEqualTo(403);
    assertThat(call(owner, HttpMethod.GET, TECHNICIANS + "?search=a", null).body().path("code").asString())
        .isEqualTo("VALIDATION_ERROR");
    assertThat(call(technician, HttpMethod.GET, OWNERS + "/directory?search=" + "a".repeat(101), null).status())
        .isEqualTo(400);

    var statuses = new ArrayList<Integer>();
    // The search of a single letter above was already one read.
    for (var i = 0; i < 59; i++) {
      statuses.add(call(owner, HttpMethod.GET, TECHNICIANS + "?search=" + tag, null).status());
    }
    assertThat(statuses).containsOnly(200);
    var throttled = mockCall(owner, TECHNICIANS + "?search=" + tag);
    assertThat(throttled.getStatus()).isEqualTo(429);
    assertThat(throttled.getHeader("Retry-After")).isEqualTo("60");
  }

  private JsonNode technicians(Account caller, String query) {
    var answer = call(caller, HttpMethod.GET, TECHNICIANS + "?" + query, null);
    assertThat(answer.status()).as("%s: %s", query, answer.body()).isEqualTo(200);
    return answer.body();
  }

  private JsonNode owners(Account caller, String query) {
    var answer = call(caller, HttpMethod.GET, OWNERS + "/directory?" + query, null);
    assertThat(answer.status()).as("%s: %s", query, answer.body()).isEqualTo(200);
    return answer.body();
  }

  private static void assertAbsent(JsonNode field) {
    assertThat(field.isNull() || field.isMissingNode()).as("absent: %s", field).isTrue();
  }

  private static List<Long> ids(JsonNode page) {
    return ids(page, "id");
  }

  private static List<Long> ids(JsonNode page, String field) {
    var ids = new ArrayList<Long>();
    page.path("content").forEach(entry -> ids.add(entry.path(field).asLong()));
    return ids;
  }

  private void metrics(Account technician, int completedServices, double ratingSum, int ratingCount) {
    var metrics = new TechnicianMetricsProjectionPersistenceEntity();
    metrics.setTechnicianProfileId(technician.profileId());
    metrics.setCompletedServicesCount(completedServices);
    metrics.setRatingSum(ratingSum);
    metrics.setRatingCount(ratingCount);
    metrics.setAverageRating(ratingSum / ratingCount);
    metricsRepository.save(metrics);
  }

  private long site(Account owner, String name) {
    return siteRepository.save(AssetsDomainFixtures.siteBuilder()
        .id(null).version(null).ownerId(owner.profileId()).name(name).build()).getSiteId();
  }

  private long unit(Account owner, long siteId) {
    return created(owner, "/api/v1/assets/equipments", """
        {"site_id": %d, "uid": "%s", "name": "Cold Room", "equipment_type": "COLD_ROOM",
         "min_celsius": 2.0, "max_celsius": 8.0, "reminder_interval_days": 90}""".formatted(siteId, shortId()));
  }

  /** Raises a request on a unit and assigns it to the technician. */
  private long order(Account owner, Account technician, long equipmentId) {
    var id = created(owner, "/api/v1/service-requests", """
        {"equipment_id": %d, "type": "REPAIR", "priority": "HIGH",
         "description": "The unit does not hold its range"}""".formatted(equipmentId));
    var assigned = call(owner, HttpMethod.PUT, "/api/v1/service-requests/" + id + "/assign",
        "{\"technician_profile_id\": %d}".formatted(technician.profileId()));
    assertThat(assigned.status()).as("assign: %s", assigned.body()).isEqualTo(200);
    return id;
  }

  /** Accepts, starts and completes an assigned request as its technician. */
  private void complete(long serviceRequestId, Account technician) {
    var path = "/api/v1/service-requests/" + serviceRequestId;
    assertThat(call(technician, HttpMethod.PUT, path + "/accept", null).status()).isEqualTo(200);
    var started = call(technician, HttpMethod.PUT, path + "/start", null);
    assertThat(started.status()).as("start: %s", started.body()).isEqualTo(200);
    var completed = call(technician, HttpMethod.POST, "/api/v1/interventions", """
        {"service_request_id": %d, "client_generated_id": "%s", "diagnosis": "Compressor relay burnt",
         "actions_taken": "Replaced the start relay"}""".formatted(serviceRequestId, UUID.randomUUID()));
    assertThat(completed.status()).as("complete: %s", completed.body()).isEqualTo(201);
  }

  private Account owner(String fullName) {
    return signUp("owner", "WEB", fullName, "\"ruc\": %d".formatted(RUC.incrementAndGet()),
        "/api/v1/profiles/owners/user/", null);
  }

  private Account technician(String fullName, String speciality) {
    var certification = "CERT-" + shortId();
    return signUp("technician", "MOBILE", fullName,
        "\"speciality\": \"%s\", \"certification_number\": \"%s\"".formatted(speciality, certification),
        "/api/v1/profiles/technicians/user/", certification);
  }

  private Account signUp(String role, String channel, String fullName, String roleFields, String profilePath,
                         String certification) {
    var username = role.charAt(0) + shortId();
    var signedUp = call(null, HttpMethod.POST, "/api/v1/authentication/sign-up/" + role, """
        {"username": "%s", "password": "%s", "email": "%s@example.com", "full_name": "%s",
         "phone": "+51 987654321", "street": "Av. Primavera", "number": "123", "city": "Lima",
         "postal_code": "15023", "country": "Peru", "accepted_legal_version": "2026-12-04",
         %s}""".formatted(username, PASSWORD, username, fullName, roleFields));
    assertThat(signedUp.status()).as("sign-up: %s", signedUp.body()).isEqualTo(201);
    var signedIn = call(null, HttpMethod.POST, "/api/v1/authentication/sign-in/local",
        "{\"username\": \"%s\", \"password\": \"%s\", \"channel\": \"%s\"}".formatted(username, PASSWORD, channel));
    assertThat(signedIn.status()).as("sign-in: %s", signedIn.body()).isEqualTo(200);
    var token = signedIn.body().path("token").asString();
    var profile = call(new Account(token, 0, null), HttpMethod.GET,
        profilePath + signedIn.body().path("id").asLong(), null);
    assertThat(profile.status()).as("profile: %s", profile.body()).isEqualTo(200);
    return new Account(token, profile.body().path("id").asLong(), certification);
  }

  private long created(Account caller, String path, String body) {
    var answer = call(caller, HttpMethod.POST, path, body);
    assertThat(answer.status()).as("%s: %s", path, answer.body()).isEqualTo(201);
    return answer.body().path("id").asLong();
  }

  private static String shortId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  /** Eight random lower-case letters. */
  private static String letters() {
    var letters = new StringBuilder();
    for (var digit : UUID.randomUUID().toString().replace("-", "").substring(0, 8).toCharArray()) {
      letters.append((char) ('a' + Character.digit(digit, 16)));
    }
    return letters.toString();
  }

  private static String encode(String text) {
    return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
  }

  private MockHttpServletResponse mockCall(Account caller, String path) {
    try {
      return mockMvc.perform(MockMvcRequestBuilders.get(URI.create(path)).header("Authorization", "Bearer " + caller.token()))
          .andReturn().getResponse();
    } catch (Exception e) {
      throw new IllegalStateException("GET " + path, e);
    }
  }

  private Answer call(Account caller, HttpMethod method, String path, String body) {
    try {
      var request = MockMvcRequestBuilders.request(method, URI.create(path));
      if (caller != null) {
        request.header("Authorization", "Bearer " + caller.token());
      }
      if (body != null) {
        request.contentType(MediaType.APPLICATION_JSON).content(body);
      }
      var response = mockMvc.perform(request).andReturn().getResponse();
      var content = response.getContentAsString(StandardCharsets.UTF_8);
      return new Answer(response.getStatus(), objectMapper.readTree(content.isBlank() ? "{}" : content));
    } catch (Exception e) {
      throw new IllegalStateException(method + " " + path, e);
    }
  }
}
