package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProvisionnementMemoire;
import ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Filtre du jeton SCIM (ADR 0111) : quota par tenant authentifié (429 au format SCIM, avec {@code Retry-After}), et requête laissée
 * anonyme, sans rien compter, quand le jeton est absent ou refusé.
 */
class FiltreJetonScimTest {

    private static final SecretScim SECRET = new SecretScim("k".repeat(43));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ProvisionnementMemoire memoire = new ProvisionnementMemoire();
    private final List<CleDebit> comptees = new ArrayList<>();
    private Optional<Duration> attente = Optional.empty();
    private final LimiteDebit limite = cle -> {
        comptees.add(cle);
        return attente;
    };
    private final FiltreJetonScim filtre = new FiltreJetonScim(new VerifierJetonScimGestionnaire(memoire,
            new RegistreLocatairesFixe(Set.of(locataire))), limite);
    private final MockHttpServletResponse reponse = new MockHttpServletResponse();
    private final MockFilterChain chaine = new MockFilterChain();

    private MockHttpServletRequest requete(String autorisation) {
        MockHttpServletRequest requete = new MockHttpServletRequest("GET", "/scim/v2/Users");
        requete.addHeader(HttpHeaders.AUTHORIZATION, autorisation);
        return requete;
    }

    private String jetonValide() {
        memoire.remplacer(JetonScim.emettre(locataire, SECRET, Instant.parse("2026-12-04T12:00:00Z")));
        return "Bearer " + locataire.valeur() + "." + SECRET.valeur();
    }

    @Test
    void doitServirUnTenantDansSonQuotaEtLeCompterSousSaPortee() throws Exception {
        // Arrange
        MockHttpServletRequest requete = requete(jetonValide());

        // Act
        filtre.doFilter(requete, reponse, chaine);

        // Assert
        assertThat(chaine.getRequest()).isSameAs(requete);
        assertThat(comptees).containsExactly(new CleDebit(CleDebit.Portee.SCIM_TENANT, locataire.valeur().toString()));
    }

    @Test
    void doitRendre429AuFormatSCIMAvecLeDelaiArrondiAuDessus() throws Exception {
        // Arrange
        attente = Optional.of(Duration.ofMillis(1_200));

        // Act
        filtre.doFilter(requete(jetonValide()), reponse, chaine);

        // Assert
        assertThat(chaine.getRequest()).isNull();
        assertThat(reponse.getStatus()).isEqualTo(429);
        assertThat(reponse.getHeader("Retry-After")).isEqualTo("2");
        assertThat(reponse.getContentType()).startsWith("application/scim+json");
        assertThat(reponse.getContentAsString()).contains("\"status\":\"429\"", "identite.scim.trop-de-requetes")
                .doesNotContain(SECRET.valeur());
    }

    @Test
    void doitAnnoncerAuMoinsUneSecondeDAttente() throws Exception {
        // Arrange
        attente = Optional.of(Duration.ZERO);

        // Act
        filtre.doFilter(requete(jetonValide()), reponse, chaine);

        // Assert
        assertThat(reponse.getHeader("Retry-After")).isEqualTo("1");
    }

    @Test
    void doitLaisserAnonymeSansRienCompterUnJetonRefuse() throws Exception {
        // Arrange
        jetonValide();
        MockHttpServletRequest requete = requete("Bearer " + locataire.valeur() + "." + "x".repeat(43));

        // Act
        filtre.doFilter(requete, reponse, chaine);

        // Assert
        assertThat(chaine.getRequest()).isSameAs(requete);
        assertThat(comptees).isEmpty();
    }
}
