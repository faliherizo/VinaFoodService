package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ApprouverDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DemanderDestructionCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReactiverLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ApprouverDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DemanderDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ReactiverLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireDestructionRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireDestructionGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.DestructionVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.ApprobationParLeDemandeur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionDejaDemandee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionDejaExecutee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.DestructionIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireDetruit;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireNonSuspendu;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifSuspension;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireRepositoryMemoire;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.DEMANDEUR;
import static ca.vinaitsolution.vinafoodservice.locataire.doublure.DestructionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Destruction d'un tenant sur doublures (MT-09 b) : préalables (CA-1, CA-5), double validation (CA-2), attestation (CA-3, CA-4). */
class CommandesDestructionTest {

    private static final String MOTIF = "Fin du contrat signé";
    private final LocataireRepositoryMemoire locataires = new LocataireRepositoryMemoire();
    private final DestructionMemoire destructions = new DestructionMemoire();
    private final List<LocataireId> effaces = new ArrayList<>();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final Horloge horloge = new Horloge() {
        @Override
        public Instant maintenant() {
            return MAINTENANT;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.of(2026, 11, 12);
        }
    };
    private final DemanderDestructionGestionnaire demande = new DemanderDestructionGestionnaire(locataires, destructions, horloge);
    private final ApprouverDestructionGestionnaire approbation = new ApprouverDestructionGestionnaire(destructions, tenant -> {
        effaces.add(tenant);
        return Map.of("patient.patient", 4L, "alerte.alerte", 1L);
    }, new ApprouverDestructionGestionnaire.Services(new TransactionDirecte(), horloge, contenu -> Integer.toHexString(contenu.length())
            .repeat(64).substring(0, 64), Duration.ofDays(35), publies::add));

    /** Exécute sans transaction réelle. */
    private static final class TransactionDirecte implements ca.vinaitsolution.vinafoodservice.locataire.application.port.TransactionPlateforme {

        @Override
        public <T> T executer(java.util.function.Supplier<T> traitement) {
            return traitement.get();
        }
    }

    @Test
    void doitRefuserLaDestructionDUnTenantActif() {
        // Arrange
        Locataire actif = inscrit(false);

        // Act & Assert
        assertThatExceptionOfType(LocataireNonSuspendu.class).isThrownBy(() -> demander(actif, actif.profil().code().valeur()));
    }

    @Test
    void doitRefuserUnCodeDeConfirmationErrone() {
        // Arrange
        Locataire suspendu = inscrit(true);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> demander(suspendu, "autre-code"))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("codeConfirmation",
                        "locataire.code-confirmation-incorrect")));
    }

    @Test
    void doitRefuserUnTenantInconnu() {
        // Arrange
        DemanderDestructionCommande commande = new DemanderDestructionCommande(new LocataireId(UUID.randomUUID()), MOTIF, "x", DEMANDEUR);

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> demande.traiter(commande));
    }

    @Test
    void doitRefuserUneSecondeDemande() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act & Assert
        assertThatExceptionOfType(DestructionDejaDemandee.class).isThrownBy(() -> demander(suspendu, suspendu.profil().code().valeur()));
    }

    @Test
    void doitRefuserLApprobationParLeDemandeurSansRienEffacer() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act & Assert
        assertThatExceptionOfType(ApprobationParLeDemandeur.class).isThrownBy(() -> approbation.traiter(new ApprouverDestructionCommande(
                suspendu.id(), new Acteur(DEMANDEUR.sujet()))));
    }

    @Test
    void doitEffacerEtAttesterApresLApprobationDUneAutrePersonne() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act
        approbation.traiter(new ApprouverDestructionCommande(suspendu.id(), APPROBATEUR));

        // Assert
        assertThat(effaces).containsExactly(suspendu.id());
        Optional<DestructionVue> vue = new LireDestructionGestionnaire(destructions).traiter(new LireDestructionRequete(suspendu.id()));
        assertThat(vue).get().satisfies(destruction -> {
            assertThat(destruction.demandeur()).isEqualTo("operateur-a");
            assertThat(destruction.motif()).isEqualTo(MOTIF);
            assertThat(destruction.attestation()).get().satisfies(attestation -> {
                assertThat(attestation.approbateur()).isEqualTo("operateur-b");
                assertThat(attestation.total()).isEqualTo(5);
                assertThat(attestation.decompte()).containsEntry("patient.patient", 4L);
                assertThat(attestation.sauvegardesExpirentLe()).isEqualTo(MAINTENANT.plus(Duration.ofDays(35)));
                assertThat(attestation.empreinte()).hasSize(64);
            });
        });
    }

    @Test
    void doitAnnoncerLEffacementPourQueLesModulesRetirentCeQuIlsGardentHorsDeLaBase() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act
        approbation.traiter(new ApprouverDestructionCommande(suspendu.id(), APPROBATEUR));

        // Assert
        assertThat(publies).containsExactly(new LocataireEfface(suspendu.id()));
    }

    @Test
    void doitNeRienAnnoncerSiLApprobationEstRefusee() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act
        Throwable refus = catchThrowable(() -> approbation.traiter(new ApprouverDestructionCommande(suspendu.id(),
                new Acteur(DEMANDEUR.sujet()))));

        // Assert
        assertThat(refus).isInstanceOf(ApprobationParLeDemandeur.class);
        assertThat(publies).isEmpty();
    }

    @Test
    void doitRefuserUneSecondeApprobation() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());
        approbation.traiter(new ApprouverDestructionCommande(suspendu.id(), APPROBATEUR));

        // Act & Assert
        assertThatExceptionOfType(DestructionDejaExecutee.class).isThrownBy(() -> approbation.traiter(new ApprouverDestructionCommande(
                suspendu.id(), new Acteur("operateur-c"))));
    }

    @Test
    void doitRefuserLApprobationSansDemande() {
        // Arrange
        ApprouverDestructionCommande commande = new ApprouverDestructionCommande(new LocataireId(UUID.randomUUID()), APPROBATEUR);

        // Act & Assert
        assertThatExceptionOfType(DestructionIntrouvable.class).isThrownBy(() -> approbation.traiter(commande));
    }

    @Test
    void doitRefuserLaReactivationDUnTenantDetruit() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());
        approbation.traiter(new ApprouverDestructionCommande(suspendu.id(), APPROBATEUR));
        ReactiverLocataireGestionnaire reactivation = new ReactiverLocataireGestionnaire(locataires, destructions);

        // Act & Assert
        assertThatExceptionOfType(LocataireDetruit.class).isThrownBy(() -> reactivation.traiter(new ReactiverLocataireCommande(suspendu.id())));
    }

    @Test
    void doitReactiverUnTenantDontLaDestructionEstSeulementDemandee() {
        // Arrange
        Locataire suspendu = inscrit(true);
        demander(suspendu, suspendu.profil().code().valeur());

        // Act
        new ReactiverLocataireGestionnaire(locataires, destructions).traiter(new ReactiverLocataireCommande(suspendu.id()));

        // Assert
        assertThat(locataires.charger(suspendu.id())).get().extracting(Locataire::estActif).isEqualTo(true);
    }

    private Locataire inscrit(boolean estSuspendu) {
        Locataire locataire = LocataireFabrique.locataire(LocataireFabrique.codeUnique().substring(0, 30));
        locataires.ajouter(locataire);
        if (estSuspendu) {
            locataire.suspendre(new MotifSuspension("Contrat résilié par l'établissement"));
            locataires.mettreAJour(locataire);
        }
        return locataire;
    }

    private void demander(Locataire locataire, String code) {
        demande.traiter(new DemanderDestructionCommande(locataire.id(), MOTIF, code, DEMANDEUR));
    }
}
