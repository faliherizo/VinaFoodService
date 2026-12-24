package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.CreerValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.ModifierValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.RemplacerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.RetirerValeurCatalogueCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.CreerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.ModifierValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RemplacerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.RetirerValeurCatalogueGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.validator.CreerCorrespondanceValidator;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurCatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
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

/** Gestionnaires des catalogues (MT-04) contre la doublure en mémoire. */
class CommandesCatalogueTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-10");
    private static final Map<String, String> LIBELLES = Map.of("fr-CA", "Préparation crue");

    private final CataloguesMemoire memoire = new CataloguesMemoire();
    private final Catalogue preparations = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()),
            "type-preparation");
    private final LocataireId locataire = preparations.locataire();
    private final CreerCatalogueGestionnaire creationCatalogue = new CreerCatalogueGestionnaire(memoire,
            UUID::randomUUID, horloge());
    private final CreerValeurCatalogueGestionnaire creationValeur = new CreerValeurCatalogueGestionnaire(memoire, memoire,
            UUID::randomUUID, horloge());
    private final ModifierValeurCatalogueGestionnaire modification = new ModifierValeurCatalogueGestionnaire(memoire);
    private final RetirerValeurCatalogueGestionnaire retrait = new RetirerValeurCatalogueGestionnaire(memoire);
    private final CreerCorrespondanceGestionnaire creationCorrespondance = new CreerCorrespondanceGestionnaire(
            new CreerCorrespondanceValidator(memoire, memoire, horloge()), memoire, UUID::randomUUID);
    private final RemplacerCorrespondanceGestionnaire remplacement = new RemplacerCorrespondanceGestionnaire(memoire,
            memoire, UUID::randomUUID);

    CommandesCatalogueTest() {
        memoire.ajouter(preparations);
    }

    @Test
    void doitCreerUnCatalogueDansLeTenant() {
        // Act
        CatalogueId id = creationCatalogue.traiter(new CreerCatalogueCommande(locataire, "allergene", LIBELLES,
                CatalogueFabrique.CREATRICE));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(catalogue -> {
            assertThat(catalogue.code().valeur()).isEqualTo("allergene");
            assertThat(catalogue.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(catalogue.revision().auteur()).contains(CatalogueFabrique.CREATRICE);
            assertThat(catalogue.revision().le()).isEqualTo(horloge().maintenant());
        });
    }

    @Test
    void doitRapporterLeCodeEtLesLibellesInvalidesDuCatalogueEnUnePasse() {
        // Arrange
        CreerCatalogueCommande commande = new CreerCatalogueCommande(locataire, "Allergène", Map.of(),
                CatalogueFabrique.CREATRICE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCatalogue.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "libelles");
    }

    @Test
    void doitMettreLaValeurEnVigueurAujourdhuiSansDateFournie() {
        // Act
        ValeurCatalogueId id = creationValeur.traiter(new CreerValeurCatalogueCommande(locataire, preparations.id(),
                "CRU", LIBELLES, 5, Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(valeur -> {
            assertThat(valeur.periode().effetDu()).isEqualTo(AUJOURDHUI);
            assertThat(valeur.presentation().ordre().valeur()).isEqualTo(5);
            assertThat(valeur.appartientA(preparations.id())).isTrue();
        });
    }

    @Test
    void doitMettreLaValeurEnVigueurALaDateFournie() {
        // Act
        ValeurCatalogueId id = creationValeur.traiter(new CreerValeurCatalogueCommande(locataire, preparations.id(),
                "CRU", LIBELLES, 0, Optional.of(LocalDate.parse("2027-01-01"))));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(valeur -> valeur.periode().effetDu())
                .isEqualTo(LocalDate.parse("2027-01-01"));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDeLaValeurAvantDeChercherLeCatalogue() {
        // Arrange
        CreerValeurCatalogueCommande commande = new CreerValeurCatalogueCommande(locataire,
                new CatalogueId(UUID.randomUUID()), "cru", Map.of("en-CA", "Cru"), -1, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationValeur.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "libelles", "ordre");
    }

    @Test
    void doitRefuserUneValeurDansUnCatalogueDUnAutreTenant() {
        // Arrange
        CreerValeurCatalogueCommande commande = new CreerValeurCatalogueCommande(new LocataireId(UUID.randomUUID()),
                preparations.id(), "CRU", LIBELLES, 0, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CatalogueIntrouvable.class).isThrownBy(() -> creationValeur.traiter(commande));
    }

    @Test
    void doitModifierLibellesEtOrdreDUneValeur() {
        // Arrange
        ValeurCatalogue cru = valeur("CRU");

        // Act
        modification.traiter(new ModifierValeurCatalogueCommande(locataire, preparations.id(), cru.id(),
                Map.of("fr-CA", "Cru lavé"), 9));

        // Assert
        assertThat(memoire.charger(locataire, cru.id())).get().extracting(ValeurCatalogue::presentation)
                .isEqualTo(CatalogueFabrique.presentation("Cru lavé", 9));
    }

    @Test
    void doitRapporterLesLibellesEtLOrdreInvalidesDeLaModification() {
        // Arrange
        ModifierValeurCatalogueCommande commande = new ModifierValeurCatalogueCommande(locataire, preparations.id(),
                valeur("CRU").id(), Map.of(), 10_000);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("libelles", "ordre");
    }

    @Test
    void doitRefuserDeModifierUneValeurDUnAutreCatalogue() {
        // Arrange
        ModifierValeurCatalogueCommande commande = new ModifierValeurCatalogueCommande(locataire,
                new CatalogueId(UUID.randomUUID()), valeur("CRU").id(), LIBELLES, 0);

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRetirerUneValeurDuCatalogue() {
        // Arrange
        ValeurCatalogue cru = valeur("CRU");

        // Act
        retrait.traiter(new RetirerValeurCatalogueCommande(locataire, preparations.id(), cru.id(), AUJOURDHUI));

        // Assert
        assertThat(memoire.charger(locataire, cru.id())).get().extracting(valeur -> valeur.periode().effetAu())
                .isEqualTo(Optional.of(AUJOURDHUI));
    }

    @Test
    void doitRefuserDeRetirerUneValeurInconnue() {
        // Arrange
        RetirerValeurCatalogueCommande commande = new RetirerValeurCatalogueCommande(locataire, preparations.id(),
                new ValeurCatalogueId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> retrait.traiter(commande));
    }

    @Test
    void doitCreerUneCorrespondanceEnVigueurAujourdhui() {
        // Arrange
        ValeurCatalogue cru = valeur("CRU");

        // Act
        CorrespondanceId id = creationCorrespondance.traiter(new CreerCorrespondanceCommande(locataire,
                preparations.id(), "FOURN-A", "FRZ-C", cru.id(), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(correspondance -> {
            assertThat(correspondance.cible()).isEqualTo(cru.id());
            assertThat(correspondance.origine()).isEqualTo(CatalogueFabrique.origine("FOURN-A", "FRZ-C"));
            assertThat(correspondance.periode().effetDu()).isEqualTo(AUJOURDHUI);
        });
    }

    @Test
    void doitRapporterLeSystemeEtLeCodeSourceInvalidesEnUnePasse() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(locataire, preparations.id(), "sil p", " ",
                valeur("CRU").id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCorrespondance.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("systemeSource", "codeSource");
    }

    @Test
    void doitRefuserUneCorrespondanceDansUnCatalogueDUnAutreTenant() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(new LocataireId(UUID.randomUUID()),
                preparations.id(), "FOURN-A", "FRZ-C", valeur("CRU").id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CatalogueIntrouvable.class).isThrownBy(() -> creationCorrespondance.traiter(commande));
    }

    @Test
    void doitRefuserUneCibleInconnue() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(locataire, preparations.id(), "FOURN-A",
                "FRZ-C", new ValeurCatalogueId(UUID.randomUUID()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCorrespondance.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    @Test
    void doitRemplacerUneCorrespondanceParUneNouvelleCible() {
        // Arrange
        Correspondance ancienne = correspondance(valeur("CRU"));
        ValeurCatalogue gouttelettes = valeur("GOUTTELETTES");

        // Act
        CorrespondanceId id = remplacement.traiter(new RemplacerCorrespondanceCommande(locataire, preparations.id(),
                ancienne.id(), gouttelettes.id(), AUJOURDHUI));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Correspondance::cible).isEqualTo(gouttelettes.id());
        assertThat(memoire.charger(locataire, ancienne.id())).get().extracting(relue -> relue.periode().effetAu())
                .isEqualTo(Optional.of(AUJOURDHUI));
    }

    @Test
    void doitRefuserDeRemplacerUneCorrespondanceDUnAutreCatalogue() {
        // Arrange
        RemplacerCorrespondanceCommande commande = new RemplacerCorrespondanceCommande(locataire,
                new CatalogueId(UUID.randomUUID()), correspondance(valeur("CRU")).id(), valeur("AIR").id(),
                AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceIntrouvable.class).isThrownBy(() -> remplacement.traiter(commande));
    }

    @Test
    void doitRefuserUneNouvelleCibleInconnue() {
        // Arrange
        RemplacerCorrespondanceCommande commande = new RemplacerCorrespondanceCommande(locataire, preparations.id(),
                correspondance(valeur("CRU")).id(), new ValeurCatalogueId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    private ValeurCatalogue valeur(String code) {
        ValeurCatalogue valeur = CatalogueFabrique.valeur(preparations, code);
        memoire.ajouter(valeur);
        return valeur;
    }

    private Correspondance correspondance(ValeurCatalogue cible) {
        Correspondance correspondance = CatalogueFabrique.correspondance(cible, CatalogueFabrique.origine("FOURN-A", "C1"));
        memoire.ajouter(correspondance);
        return correspondance;
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-10T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
