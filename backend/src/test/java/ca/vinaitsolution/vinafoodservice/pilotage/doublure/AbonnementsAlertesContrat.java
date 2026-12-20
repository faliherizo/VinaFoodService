package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des abonnements aux alertes (VF-50), joué contre la doublure en mémoire et contre l'adaptateur PostgreSQL. */
public interface AbonnementsAlertesContrat {

    Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    Acteur CHEF = new Acteur("chef");

    AbonnementsAlertesRepository abonnements();

    LocataireId locataire();

    LocataireId autreLocataire();

    @Test
    default void doitRelireLesCiblesRemplaceesDansLeurOrdre() {
        // Arrange
        UUID site = UUID.randomUUID();
        Abonne abonne = Abonne.utilisateur(CHEF);
        CibleAbonnement surplus = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);
        CibleAbonnement date = new CibleAbonnement(Optional.of(site), TypeAlerte.DATE_LIMITE);
        abonnements().remplacer(new AbonnementAlertes(locataire(), abonne, List.of(new CibleAbonnement(Optional.empty(), TypeAlerte.ECART))),
                CHEF, LE);

        // Act
        abonnements().remplacer(new AbonnementAlertes(locataire(), abonne, List.of(surplus, date)), CHEF, LE.plusSeconds(60));

        // Assert
        assertThat(abonnements().charger(locataire(), abonne).cibles()).containsExactly(date, surplus);
    }

    @Test
    default void doitDesabonnerParUnAbonnementVideEtNeRendreQueLesAbonnementsNonVides() {
        // Arrange
        Abonne chef = Abonne.utilisateur(CHEF);
        Abonne role = Abonne.role(UUID.randomUUID());
        CibleAbonnement cible = new CibleAbonnement(Optional.empty(), TypeAlerte.UTILISER_EN_PRIORITE);
        abonnements().remplacer(new AbonnementAlertes(locataire(), chef, List.of(cible)), CHEF, LE);
        abonnements().remplacer(new AbonnementAlertes(locataire(), role, List.of(cible)), CHEF, LE);

        // Act
        abonnements().remplacer(AbonnementAlertes.aucun(locataire(), chef), CHEF, LE);

        // Assert
        assertThat(abonnements().charger(locataire(), chef).estVide()).isTrue();
        assertThat(abonnements().tous(locataire())).singleElement().satisfies(abonnement -> {
            assertThat(abonnement.abonne()).isEqualTo(role);
            assertThat(abonnement.cibles()).containsExactly(cible);
        });
    }

    @Test
    default void doitRendreLesAbonnementsDesRolesPuisDesPersonnes() {
        // Arrange
        Abonne role = Abonne.role(UUID.randomUUID());
        CibleAbonnement cible = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);
        abonnements().remplacer(new AbonnementAlertes(locataire(), Abonne.utilisateur(CHEF), List.of(cible)), CHEF, LE);
        abonnements().remplacer(new AbonnementAlertes(locataire(), role, List.of(cible)), CHEF, LE);

        // Act
        List<AbonnementAlertes> tous = abonnements().tous(locataire());

        // Assert
        assertThat(tous).extracting(AbonnementAlertes::abonne).containsExactly(role, Abonne.utilisateur(CHEF));
    }

    @Test
    default void doitIsolerLesTenants() {
        // Arrange
        Abonne abonne = Abonne.utilisateur(CHEF);
        abonnements().remplacer(new AbonnementAlertes(autreLocataire(), abonne,
                List.of(new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS))), CHEF, LE);

        // Act
        AbonnementAlertes charge = abonnements().charger(locataire(), abonne);

        // Assert
        assertThat(charge.estVide()).isTrue();
        assertThat(abonnements().tous(locataire())).isEmpty();
    }
}
