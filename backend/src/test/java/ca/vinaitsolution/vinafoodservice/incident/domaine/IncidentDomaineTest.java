package ca.vinaitsolution.vinafoodservice.incident.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.exception.EvenementClos;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.PermissionIncident;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.StatutEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.TexteRubrique;
import ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Règles des événements de sécurité (ST-12 a) : rubriques, rapport, règles de détection, événement clos immuable (CA-4). */
class IncidentDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final RapportPostEvenement RAPPORT = new RapportPostEvenement("Partage de session", "Compte suspendu", "Formation");

    @Test
    void doitClorUnEvenementPuisRefuserToutChangement() {
        // Arrange
        EvenementSecurite evenement = IncidentFabrique.signale(LOCATAIRE, "acteur-1", MAINTENANT);
        evenement.clore(new EvenementSecurite.Cloture(RAPPORT, MAINTENANT));

        // Act & Assert
        assertThatExceptionOfType(EvenementClos.class).isThrownBy(() -> evenement.completer(IncidentFabrique.rubriques("Autre")));
    }

    @Test
    void doitPasserDOuvertAClosAvecLesRubriquesCompletees() {
        // Arrange
        EvenementSecurite evenement = IncidentFabrique.signale(LOCATAIRE, "acteur-1", MAINTENANT);
        StatutEvenement avant = evenement.statut();
        evenement.completer(IncidentFabrique.rubriques("Compte suspendu"));

        // Act
        evenement.clore(new EvenementSecurite.Cloture(RAPPORT, MAINTENANT));

        // Assert
        assertThat(avant).isEqualTo(StatutEvenement.OUVERT);
        assertThat(evenement.statut()).isEqualTo(StatutEvenement.CLOS);
        assertThat(evenement.rubriques().mesures()).isEqualTo("Compte suspendu");
    }

    @Test
    void doitRefuserUneSecondeCloture() {
        // Arrange
        EvenementSecurite evenement = IncidentFabrique.signale(LOCATAIRE, "acteur-1", MAINTENANT);
        evenement.clore(new EvenementSecurite.Cloture(RAPPORT, MAINTENANT));

        // Act & Assert
        assertThatExceptionOfType(EvenementClos.class).isThrownBy(() -> evenement.clore(new EvenementSecurite.Cloture(RAPPORT, MAINTENANT)));
    }

    @ParameterizedTest
    @CsvSource({"0, 60, false", "1, 60, true", "1000, 1, true", "1001, 60, false", "5, 0, false", "5, 1440, true", "5, 1441, false"})
    void doitBornerLesSeuils(int seuil, long minutes, boolean admis) {
        // Act
        boolean resultat = RegleDetection.seuilAdmis(seuil) && RegleDetection.fenetreAdmise(Duration.ofMinutes(minutes));

        // Assert
        assertThat(resultat).isEqualTo(admis);
    }

    @Test
    void doitRefuserDesSeuilsHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegleDetection(0, Duration.ofHours(1)));
    }

    @Test
    void doitRefuserUneFenetreHorsBornes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegleDetection(5, Duration.ofDays(2)));
    }

    @Test
    void doitRefuserUnePeriodeInverseeEtDesPersonnesIncoherentes() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Rubriques.Periode(MAINTENANT, MAINTENANT.minusSeconds(1)));
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "3, -1", "3, 4"})
    void doitRefuserDesNombresDePersonnesIncoherents(long concernees, long auQuebec) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Rubriques.Personnes(concernees, auQuebec));
    }

    @ParameterizedTest
    @CsvSource(value = {"' ', Circonstances, Mesures", "Identifiants, ' ', Mesures", "Identifiants, Circonstances, ' '"})
    void doitRefuserUneRubriqueVide(String renseignements, String circonstances, String mesures) {
        // Arrange
        Rubriques.Periode periode = new Rubriques.Periode(MAINTENANT, MAINTENANT);
        Rubriques.Personnes personnes = new Rubriques.Personnes(1, 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Rubriques(renseignements, circonstances, periode, MAINTENANT, personnes, mesures));
    }

    @ParameterizedTest
    @CsvSource(value = {"' ', Actions, Mesures", "Causes, ' ', Mesures", "Causes, Actions, ' '"})
    void doitRefuserUnRapportIncomplet(String causes, String actions, String mesures) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RapportPostEvenement(causes, actions, mesures));
    }

    @Test
    void doitBornerLesTextesEtExposerLaPermission() {
        // Act
        boolean tropLong = TexteRubrique.estValide("x".repeat(TexteRubrique.MAXIMUM + 1));

        // Assert
        assertThat(tropLong).isFalse();
        assertThat(TexteRubrique.estValide("x".repeat(TexteRubrique.MAXIMUM))).isTrue();
        assertThat(PermissionIncident.GERER.code()).isEqualTo("securite.evenements.gerer");
    }

    @Test
    void doitRefuserUneOrigineIncomplete() {
        // Arrange
        EvenementSecuriteId id = new EvenementSecuriteId(UUID.randomUUID());

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new EvenementSecurite.Origine(id, LOCATAIRE, null, "a", MAINTENANT, Optional.empty()));
    }

    @Test
    void doitRefuserUneClotureSansMoment() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new EvenementSecurite.Cloture(RAPPORT, null));
    }

    @Test
    void doitRefuserUnIdentifiantAbsent() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new EvenementSecuriteId(null));
    }
}
