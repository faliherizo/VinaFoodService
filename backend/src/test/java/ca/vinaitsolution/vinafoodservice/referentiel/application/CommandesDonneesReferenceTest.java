package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ReactiverValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.SuspendreValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ReactiverValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.SuspendreValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerCorrespondanceValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurDejaSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurNonSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CataloguesMemoire;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Gestionnaires des données de référence administrables (MT-04 bis) contre la doublure en mémoire. */
class CommandesDonneesReferenceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-24");
    private static final Acteur AUTEUR = new Acteur("auteur-test");

    private final CataloguesMemoire memoire = new CataloguesMemoire();
    private final Catalogue precautions = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "type-precaution");
    private final LocataireId locataire = precautions.locataire();
    private final ValeurCatalogue contact = CatalogueFabrique.valeur(precautions, "CONTACT");
    private final ModifierCatalogueGestionnaire modification = new ModifierCatalogueGestionnaire(memoire, horloge());
    private final SuspendreValeurCatalogueGestionnaire suspension = new SuspendreValeurCatalogueGestionnaire(memoire);
    private final ReactiverValeurCatalogueGestionnaire reactivation = new ReactiverValeurCatalogueGestionnaire(memoire);
    private final CreerCorrespondanceGestionnaire creationCorrespondance = new CreerCorrespondanceGestionnaire(
            new CreerCorrespondanceValidator(memoire, memoire, horloge()), memoire, UUID::randomUUID);

    CommandesDonneesReferenceTest() {
        memoire.ajouter(precautions);
        memoire.ajouter(contact);
    }

    @Test
    void doitModifierLesLibellesDuCatalogueSansChangerSonCode() {
        // Act
        modification.traiter(new ModifierCatalogueCommande(locataire, precautions.id(),
                Map.of("fr-CA", "Précautions additionnelles", "en-CA", "Additional precautions"), VersionAgregat.INITIALE, AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, precautions.id())).get().satisfies(catalogue -> {
            assertThat(catalogue.libelles().parLangue()).containsEntry("en-CA", "Additional precautions");
            assertThat(catalogue.code()).isEqualTo(precautions.code());
            assertThat(catalogue.revision()).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(AUTEUR),
                    Instant.parse("2026-11-24T15:00:00Z")));
        });
    }

    @Test
    void doitRendreLaNouvelleVersionDuCatalogue() {
        // Act
        VersionAgregat nouvelle = modification.traiter(new ModifierCatalogueCommande(locataire, precautions.id(),
                Map.of("fr-CA", "Précautions"), VersionAgregat.INITIALE, AUTEUR));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepasseeEnNommantLAuteurCourant() {
        // Arrange
        modification.traiter(new ModifierCatalogueCommande(locataire, precautions.id(), Map.of("fr-CA", "Première"),
                VersionAgregat.INITIALE, AUTEUR));
        ModifierCatalogueCommande concurrente = new ModifierCatalogueCommande(locataire, precautions.id(),
                Map.of("fr-CA", "Seconde"), VersionAgregat.INITIALE, new Acteur("second-auteur"));

        // Act
        Throwable refus = catchThrowable(() -> modification.traiter(concurrente));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(AUTEUR.sujet()));
        assertThat(memoire.charger(locataire, precautions.id())).get()
                .extracting(catalogue -> catalogue.libelles().parLangue().get("fr-CA")).isEqualTo("Première");
    }

    @Test
    void doitRefuserDesLibellesSansFrancaisAvantDeChercherLeCatalogue() {
        // Arrange
        ModifierCatalogueCommande commande = new ModifierCatalogueCommande(locataire, new CatalogueId(UUID.randomUUID()),
                Map.of("en-CA", "Precautions"), VersionAgregat.INITIALE, AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("libelles");
    }

    @Test
    void doitRefuserDeModifierLeCatalogueDUnAutreTenant() {
        // Arrange
        ModifierCatalogueCommande commande = new ModifierCatalogueCommande(new LocataireId(UUID.randomUUID()),
                precautions.id(), Map.of("fr-CA", "Autre"), VersionAgregat.INITIALE, AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(CatalogueIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitSuspendrePuisPersisterLaValeur() {
        // Act
        suspension.traiter(new SuspendreValeurCatalogueCommande(locataire, precautions.id(), contact.id()));

        // Assert
        assertThat(memoire.charger(locataire, contact.id())).get().extracting(ValeurCatalogue::estSuspendue).isEqualTo(true);
    }

    @Test
    void doitRefuserDeSuspendreDeuxFois() {
        // Arrange
        SuspendreValeurCatalogueCommande commande = new SuspendreValeurCatalogueCommande(locataire, precautions.id(),
                contact.id());
        suspension.traiter(commande);

        // Act & Assert
        assertThatExceptionOfType(ValeurDejaSuspendue.class).isThrownBy(() -> suspension.traiter(commande));
    }

    @Test
    void doitRefuserDeSuspendreUneValeurDUnAutreCatalogue() {
        // Arrange
        SuspendreValeurCatalogueCommande commande = new SuspendreValeurCatalogueCommande(locataire,
                new CatalogueId(UUID.randomUUID()), contact.id());

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> suspension.traiter(commande));
    }

    @Test
    void doitReactiverUneValeurSuspendue() {
        // Arrange
        suspension.traiter(new SuspendreValeurCatalogueCommande(locataire, precautions.id(), contact.id()));

        // Act
        reactivation.traiter(new ReactiverValeurCatalogueCommande(locataire, precautions.id(), contact.id()));

        // Assert
        assertThat(memoire.charger(locataire, contact.id())).get().extracting(ValeurCatalogue::estSuspendue).isEqualTo(false);
    }

    @Test
    void doitRefuserDeReactiverUneValeurProposee() {
        // Arrange
        ReactiverValeurCatalogueCommande commande = new ReactiverValeurCatalogueCommande(locataire, precautions.id(),
                contact.id());

        // Act & Assert
        assertThatExceptionOfType(ValeurNonSuspendue.class).isThrownBy(() -> reactivation.traiter(commande));
    }

    @Test
    void doitRefuserDeReactiverUneValeurDUnAutreTenant() {
        // Arrange
        ReactiverValeurCatalogueCommande commande = new ReactiverValeurCatalogueCommande(new LocataireId(UUID.randomUUID()),
                precautions.id(), contact.id());

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> reactivation.traiter(commande));
    }

    @Test
    void doitRefuserUneValeurSuspenduePourCibleDUneNouvelleCorrespondance() {
        // Arrange
        suspension.traiter(new SuspendreValeurCatalogueCommande(locataire, precautions.id(), contact.id()));
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(locataire, precautions.id(), "SIL-P", "CONT",
                contact.id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCorrespondance.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-24T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
