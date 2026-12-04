package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.InscrireLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReactiverLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.SuspendreLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.InscrireLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReactiverLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.SuspendreLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireInscrit;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireRepositoryMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Gestionnaires de la console plateforme (MT-01) contre la doublure en mémoire. */
class CommandesLocataireTest {

    private static final String MOTIF = "Contrat résilié par l'établissement";
    private final LocataireRepositoryMemoire memoire = new LocataireRepositoryMemoire();
    private final List<String> deroulement = new ArrayList<>();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final InscrireLocataireGestionnaire inscription = new InscrireLocataireGestionnaire(memoire, UUID::randomUUID,
            new InscrireLocataireGestionnaire.Services(new TransactionTracee(), evenement -> {
                deroulement.add("publication");
                publies.add(evenement);
            }));
    private final SuspendreLocataireGestionnaire suspension = new SuspendreLocataireGestionnaire(memoire);
    private final ReactiverLocataireGestionnaire reactivation = new ReactiverLocataireGestionnaire(memoire, new DestructionMemoire());

    @Test
    void doitInscrireUnTenantActif() {
        // Act
        LocataireId id = inscription.traiter(new InscrireLocataireCommande("camps-nord", "Camps du Nord",
                List.of("fr-CA", "en-CA"), "America/Toronto", "admin@camps-nord"));

        // Assert
        assertThat(memoire.charger(id)).get().satisfies(locataire -> {
            assertThat(locataire.estActif()).isTrue();
            assertThat(locataire.profil().code().valeur()).isEqualTo("camps-nord");
            assertThat(locataire.administrateurInitial().valeur()).isEqualTo("admin@camps-nord");
        });
    }

    @Test
    void doitAnnoncerLInscriptionDansLaMemeUniteDeTravail() {
        // Act
        LocataireId id = inscrit();

        // Assert
        assertThat(publies).containsExactly(new LocataireInscrit(id));
        assertThat(deroulement).containsExactly("debut", "publication", "fin");
    }

    @Test
    void doitRapporterTousLesChampsInvalidesEnUnePasse() {
        // Arrange
        InscrireLocataireCommande commande = new InscrireLocataireCommande("C", "", List.of("en-CA"), "UTC", "");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> inscription.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "nom", "languesActives", "fuseauHoraire", "administrateurInitial");
    }

    @Test
    void doitNeRienPublierPourUneInscriptionInvalide() {
        // Arrange
        InscrireLocataireCommande commande = new InscrireLocataireCommande("C", "", List.of("en-CA"), "UTC", "");

        // Act
        Throwable refus = catchThrowable(() -> inscription.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class);
        assertThat(publies).isEmpty();
        assertThat(deroulement).isEmpty();
    }

    @Test
    void doitSuspendrePuisReactiverUnTenant() {
        // Arrange
        LocataireId id = inscrit();
        suspension.traiter(new SuspendreLocataireCommande(id, MOTIF));

        // Act
        reactivation.traiter(new ReactiverLocataireCommande(id));

        // Assert
        assertThat(memoire.charger(id)).get().extracting(Locataire::estActif).isEqualTo(true);
    }

    @Test
    void doitValiderLeMotifAvantDeChercherLeTenant() {
        // Arrange
        SuspendreLocataireCommande commande = new SuspendreLocataireCommande(new LocataireId(UUID.randomUUID()), "court");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> suspension.traiter(commande));
    }

    @Test
    void doitRefuserDeSuspendreUnTenantInconnu() {
        // Arrange
        SuspendreLocataireCommande commande = new SuspendreLocataireCommande(new LocataireId(UUID.randomUUID()), MOTIF);

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> suspension.traiter(commande));
    }

    @Test
    void doitRefuserDeReactiverUnTenantInconnu() {
        // Arrange
        ReactiverLocataireCommande commande = new ReactiverLocataireCommande(new LocataireId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> reactivation.traiter(commande));
    }

    private LocataireId inscrit() {
        return inscription.traiter(new InscrireLocataireCommande("camps-sud", "Camps du Sud",
                List.of("fr-CA"), "America/Toronto", "admin@camps-sud"));
    }

    /** Unité de travail qui consigne son début et sa fin autour du traitement. */
    private final class TransactionTracee implements TransactionPlateforme {

        @Override
        public <T> T executer(Supplier<T> traitement) {
            deroulement.add("debut");
            T resultat = traitement.get();
            deroulement.add("fin");
            return resultat;
        }
    }
}
