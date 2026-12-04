package pe.edu.upc.ice.track.platform.iam.interfaces.rest;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.LegalDocuments;
import pe.edu.upc.ice.track.platform.iam.infrastructure.persistence.jpa.repositories.LegalConsentPersistenceRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the consent to the legal documents over HTTP: at registration, at sign-in and when an account
 * registered before the documents in force accepts them.
 */
@SpringBootTest
@ActiveProfiles("test")
class LegalConsentFlowTest {

  private static final String PASSWORD = "SecurePass123!";
  private static final AtomicLong RUC = new AtomicLong(20200000000L);

  @Autowired
  private WebApplicationContext context;
  @Autowired
  @Qualifier("springSecurityFilterChain")
  private Filter securityFilter;
  @Autowired
  private LegalConsentPersistenceRepository legalConsentPersistenceRepository;
  @Autowired
  private ObjectMapper objectMapper;

  private MockMvc mockMvc;

  /** Status and body of an answer. */
  private record Answer(int status, JsonNode body) {
    private String code() {
      return body.path("code").asString();
    }
  }

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilter).build();
  }

  @Test
  @DisplayName("sign-up -> stores the consent, and the sign-in reports nothing left to accept")
  void registrationStoresTheConsent() {
    var username = "o" + shortId();

    assertThat(signUpOwner(username, "\"accepted_legal_version\": \"%s\"".formatted(LegalDocuments.CURRENT_VERSION))
        .status()).isEqualTo(201);
    var signedIn = signIn(username);

    assertThat(signedIn.status()).isEqualTo(200);
    assertThat(signedIn.body().path("legal_consent_required").asBoolean()).isFalse();
    assertThat(signedIn.body().path("current_legal_version").asString()).isEqualTo(LegalDocuments.CURRENT_VERSION);
    assertThat(legalConsentPersistenceRepository.findAll())
        .anyMatch(consent -> consent.getUserId() == signedIn.body().path("id").asLong()
            && consent.getDocumentsVersion().equals(LegalDocuments.CURRENT_VERSION));
  }

  @Test
  @DisplayName("sign-up -> 400 without a version and 409 with an outdated one; no account is created")
  void registrationRequiresTheCurrentDocuments() {
    var username = "o" + shortId();

    assertThat(signUpOwner(username, null).code()).isEqualTo("VALIDATION_ERROR");
    var outdated = signUpOwner(username, "\"accepted_legal_version\": \"2020-01-01\"");

    assertThat(outdated.status()).isEqualTo(409);
    assertThat(outdated.code()).isEqualTo("LEGAL_DOCUMENTS_VERSION_CONFLICT");
    assertThat(signIn(username).status()).isEqualTo(401);
  }

  @Test
  @DisplayName("an account without the current consent is told so, and accepting it once is enough")
  void existingAccountAcceptsTheDocuments() {
    var username = "o" + shortId();
    signUpOwner(username, "\"accepted_legal_version\": \"%s\"".formatted(LegalDocuments.CURRENT_VERSION));
    var userId = signIn(username).body().path("id").asLong();
    // An account registered before these documents has no consent for them.
    legalConsentPersistenceRepository.findAll().stream()
        .filter(consent -> consent.getUserId() == userId)
        .forEach(legalConsentPersistenceRepository::delete);
    var signedIn = signIn(username);
    var token = signedIn.body().path("token").asString();
    assertThat(signedIn.body().path("legal_consent_required").asBoolean()).isTrue();

    assertThat(call(null, HttpMethod.POST, "/api/v1/authentication/legal-consent",
        acceptBody(LegalDocuments.CURRENT_VERSION)).status()).isEqualTo(401);
    assertThat(call(token, HttpMethod.POST, "/api/v1/authentication/legal-consent", acceptBody("2020-01-01")).code())
        .isEqualTo("LEGAL_DOCUMENTS_VERSION_CONFLICT");
    var accepted = call(token, HttpMethod.POST, "/api/v1/authentication/legal-consent",
        acceptBody(LegalDocuments.CURRENT_VERSION));
    var again = call(token, HttpMethod.POST, "/api/v1/authentication/legal-consent",
        acceptBody(LegalDocuments.CURRENT_VERSION));

    assertThat(accepted.status()).isEqualTo(200);
    assertThat(accepted.body().path("documents_version").asString()).isEqualTo(LegalDocuments.CURRENT_VERSION);
    assertThat(again.body().path("accepted_at").asString()).isEqualTo(accepted.body().path("accepted_at").asString());
    assertThat(call(token, HttpMethod.GET, "/api/v1/authentication/me", null)
        .body().path("legal_consent_required").asBoolean()).isFalse();
    assertThat(legalConsentPersistenceRepository.findAll().stream()
        .filter(consent -> consent.getUserId() == userId)).hasSize(1);
  }

  private Answer signUpOwner(String username, String legalField) {
    return call(null, HttpMethod.POST, "/api/v1/authentication/sign-up/owner", """
        {"username": "%s", "password": "%s", "email": "%s@example.com", "full_name": "Jane Doe",
         "phone": "+51 987654321", "street": "Av. Primavera", "number": "123", "city": "Lima",
         "postal_code": "15023", "country": "Peru", "ruc": %d%s}""".formatted(
        username, PASSWORD, username, RUC.incrementAndGet(), legalField == null ? "" : ", " + legalField));
  }

  private Answer signIn(String username) {
    return call(null, HttpMethod.POST, "/api/v1/authentication/sign-in/local",
        "{\"username\": \"%s\", \"password\": \"%s\", \"channel\": \"WEB\"}".formatted(username, PASSWORD));
  }

  private static String acceptBody(String version) {
    return "{\"accepted_legal_version\": \"%s\"}".formatted(version);
  }

  private static String shortId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  private Answer call(String token, HttpMethod method, String path, String body) {
    try {
      var request = MockMvcRequestBuilders.request(method, path);
      if (token != null) {
        request.header("Authorization", "Bearer " + token);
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
