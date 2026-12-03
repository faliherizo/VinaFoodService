package ca.vinaitsolution.vinafoodservice.commun.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Le cas imprévu (500) ne peut pas être provoqué par l'API sans défaut : il est vérifié ici, directement. */
class TraitementErreursControllerTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur ALICE = new Acteur("sujet-alice");
    private static final Instant MODIFIE_LE = Instant.parse("2026-11-27T14:03:00Z");
    private static final AnnuaireAuteurs ANNUAIRE = (locataire, auteur) ->
            Optional.ofNullable(Map.of(List.of(LOCATAIRE, ALICE), "Dre Alice Tremblay").get(List.of(locataire, auteur)));

    @Test
    void doitRepondreUneErreurInterneSansDetailPourUnImprevu() {
        // Arrange
        TraitementErreursController controleur = controleur();
        MockHttpServletResponse reponse = new MockHttpServletResponse();
        reponse.setHeader("X-Request-Id", "correlation-0001");

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.autre(new IllegalStateException("détail interne"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.erreur-interne");
        assertThat(probleme.getBody().getDetail()).isNull();
        assertThat(probleme.getBody().getInstance()).hasToString("urn:vinafood:requete:correlation-0001");
    }

    @Test
    void doitRefuserUneChaineDeRequeteMalFormeeSansErreurInterne() {
        // Arrange
        TraitementErreursController controleur = controleur();
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametresIllisibles(
                new InvalidParameterException("Invalid chunk starting at byte [0] with a value of [=] ignored"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.requete.illisible");
    }

    @Test
    void doitRefuserUneRequetePiegeeRejeteeParLePareFeuSansErreurInterne() {
        // Arrange
        TraitementErreursController controleur = controleur();
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametresIllisibles(new RequestRejectedException("caractère nul"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.requete.illisible");
    }

    @Test
    void doitNommerLeParametreObligatoireAbsent() {
        // Arrange
        TraitementErreursController controleur = controleur();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametreAbsent(
                new MissingServletRequestParameterException("installationId", "UUID"), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.validation.invalide");
        assertThat(probleme.getBody().getProperties().get("erreurs")).asString().contains("installationId", "commun.validation.requis");
    }

    @Test
    void doitNommerLAuteurEtLInstantDeLaVersionCouranteSansAutreRenseignement() {
        // Arrange
        ModificationConcurrente conflit = new Revision(new VersionAgregat(4), Optional.of(ALICE), MODIFIE_LE).concurrente();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().modificationConcurrente(conflit,
                new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(probleme.getBody().getProperties()).containsOnly(
                Map.entry("code", "commun.conflit.modification-concurrente"),
                Map.entry("auteur", "Dre Alice Tremblay"),
                Map.entry("modifieLe", "2026-11-27T14:03:00Z"));
    }

    @Test
    void doitDesignerUneAutrePersonneQuandAucunCompteNePorteLeSujet() {
        // Arrange
        ModificationConcurrente conflit = new ModificationConcurrente(Optional.of("sujet-inconnu"), MODIFIE_LE);

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().modificationConcurrente(conflit,
                new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getBody().getProperties()).containsEntry("auteur", "Une autre personne")
                .doesNotContainValue("sujet-inconnu");
    }

    @Test
    void doitDesignerUneAutrePersonnePourUneVersionAnterieureAuSuivi() {
        // Arrange
        ModificationConcurrente conflit = new ModificationConcurrente(Optional.empty(), MODIFIE_LE);

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().modificationConcurrente(conflit,
                new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getBody().getProperties()).containsEntry("auteur", "Une autre personne");
    }

    @Test
    void doitExigerLaVersionLueParUn428() {
        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().versionRequise(new VersionRequise(), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_REQUIRED);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.conflit.version-requise");
    }

    @Test
    void doitAnnoncerLaRepriseDUnDebitDepasseParUn429() {
        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().refusTemporaire(
                new DebitDepasse("identite.connexion.debit-depasse", Duration.ofMillis(1500)), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(probleme.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("2");
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "identite.connexion.debit-depasse");
    }

    @Test
    void doitAnnoncerLaRepriseDUneCapaciteDepasseeParUn503() {
        // Act
        ResponseEntity<ProblemDetail> probleme = controleur().refusTemporaire(
                new CapaciteDepassee("identite.connexion.capacite-depassee", Duration.ZERO), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(probleme.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("1");
    }

    private static TraitementErreursController controleur() {
        StaticMessageSource messages = new StaticMessageSource();
        messages.addMessage(TraitementErreursController.AUTEUR_INCONNU, Locale.getDefault(), "Une autre personne");
        return new TraitementErreursController(messages, () -> LOCATAIRE, ANNUAIRE);
    }
}
