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
    private static final Map<String, String> LIBELLES = Map.of("fr-CA", "Précautions contact");

    private final CataloguesMemoire memoire = new CataloguesMemoire();
    private final Catalogue precautions = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()),
            "type-precaution");
    private final LocataireId locataire = precautions.locataire();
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
        memoire.ajouter(precautions);
    }

    @Test
    void doitCreerUnCatalogueDansLeTenant() {
        // Act
        CatalogueId id = creationCatalogue.traiter(new CreerCatalogueCommande(locataire, "pathogene", LIBELLES,
                CatalogueFabrique.CREATRICE));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(catalogue -> {
            assertThat(catalogue.code().valeur()).isEqualTo("pathogene");
            assertThat(catalogue.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(catalogue.revision().auteur()).contains(CatalogueFabrique.CREATRICE);
            assertThat(catalogue.revision().le()).isEqualTo(horloge().maintenant());
        });
    }

    @Test
    void doitRapporterLeCodeEtLesLibellesInvalidesDuCatalogueEnUnePasse() {
        // Arrange
        CreerCatalogueCommande commande = new CreerCatalogueCommande(locataire, "Pathogène", Map.of(),
                CatalogueFabrique.CREATRICE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCatalogue.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "libelles");
    }

    @Test
    void doitMettreLaValeurEnVigueurAujourdhuiSansDateFournie() {
        // Act
        ValeurCatalogueId id = creationValeur.traiter(new CreerValeurCatalogueCommande(locataire, precautions.id(),
                "CONTACT", LIBELLES, 5, Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(valeur -> {
            assertThat(valeur.periode().effetDu()).isEqualTo(AUJOURDHUI);
            assertThat(valeur.presentation().ordre().valeur()).isEqualTo(5);
            assertThat(valeur.appartientA(precautions.id())).isTrue();
        });
    }

    @Test
    void doitMettreLaValeurEnVigueurALaDateFournie() {
        // Act
        ValeurCatalogueId id = creationValeur.traiter(new CreerValeurCatalogueCommande(locataire, precautions.id(),
                "CONTACT", LIBELLES, 0, Optional.of(LocalDate.parse("2027-01-01"))));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(valeur -> valeur.periode().effetDu())
                .isEqualTo(LocalDate.parse("2027-01-01"));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDeLaValeurAvantDeChercherLeCatalogue() {
        // Arrange
        CreerValeurCatalogueCommande commande = new CreerValeurCatalogueCommande(locataire,
                new CatalogueId(UUID.randomUUID()), "contact", Map.of("en-CA", "Contact"), -1, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationValeur.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "libelles", "ordre");
    }

    @Test
    void doitRefuserUneValeurDansUnCatalogueDUnAutreTenant() {
        // Arrange
        CreerValeurCatalogueCommande commande = new CreerValeurCatalogueCommande(new LocataireId(UUID.randomUUID()),
                precautions.id(), "CONTACT", LIBELLES, 0, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CatalogueIntrouvable.class).isThrownBy(() -> creationValeur.traiter(commande));
    }

    @Test
    void doitModifierLibellesEtOrdreDUneValeur() {
        // Arrange
        ValeurCatalogue contact = valeur("CONTACT");

        // Act
        modification.traiter(new ModifierValeurCatalogueCommande(locataire, precautions.id(), contact.id(),
                Map.of("fr-CA", "Contact renforcé"), 9));

        // Assert
        assertThat(memoire.charger(locataire, contact.id())).get().extracting(ValeurCatalogue::presentation)
                .isEqualTo(CatalogueFabrique.presentation("Contact renforcé", 9));
    }

    @Test
    void doitRapporterLesLibellesEtLOrdreInvalidesDeLaModification() {
        // Arrange
        ModifierValeurCatalogueCommande commande = new ModifierValeurCatalogueCommande(locataire, precautions.id(),
                valeur("CONTACT").id(), Map.of(), 10_000);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("libelles", "ordre");
    }

    @Test
    void doitRefuserDeModifierUneValeurDUnAutreCatalogue() {
        // Arrange
        ModifierValeurCatalogueCommande commande = new ModifierValeurCatalogueCommande(locataire,
                new CatalogueId(UUID.randomUUID()), valeur("CONTACT").id(), LIBELLES, 0);

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRetirerUneValeurDuCatalogue() {
        // Arrange
        ValeurCatalogue contact = valeur("CONTACT");

        // Act
        retrait.traiter(new RetirerValeurCatalogueCommande(locataire, precautions.id(), contact.id(), AUJOURDHUI));

        // Assert
        assertThat(memoire.charger(locataire, contact.id())).get().extracting(valeur -> valeur.periode().effetAu())
                .isEqualTo(Optional.of(AUJOURDHUI));
    }

    @Test
    void doitRefuserDeRetirerUneValeurInconnue() {
        // Arrange
        RetirerValeurCatalogueCommande commande = new RetirerValeurCatalogueCommande(locataire, precautions.id(),
                new ValeurCatalogueId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValeurCatalogueIntrouvable.class).isThrownBy(() -> retrait.traiter(commande));
    }

    @Test
    void doitCreerUneCorrespondanceEnVigueurAujourdhui() {
        // Arrange
        ValeurCatalogue contact = valeur("CONTACT");

        // Act
        CorrespondanceId id = creationCorrespondance.traiter(new CreerCorrespondanceCommande(locataire,
                precautions.id(), "SIL-P", "ISO-C", contact.id(), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(correspondance -> {
            assertThat(correspondance.cible()).isEqualTo(contact.id());
            assertThat(correspondance.origine()).isEqualTo(CatalogueFabrique.origine("SIL-P", "ISO-C"));
            assertThat(correspondance.periode().effetDu()).isEqualTo(AUJOURDHUI);
        });
    }

    @Test
    void doitRapporterLeSystemeEtLeCodeSourceInvalidesEnUnePasse() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(locataire, precautions.id(), "sil p", " ",
                valeur("CONTACT").id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCorrespondance.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("systemeSource", "codeSource");
    }

    @Test
    void doitRefuserUneCorrespondanceDansUnCatalogueDUnAutreTenant() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(new LocataireId(UUID.randomUUID()),
                precautions.id(), "SIL-P", "ISO-C", valeur("CONTACT").id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CatalogueIntrouvable.class).isThrownBy(() -> creationCorrespondance.traiter(commande));
    }

    @Test
    void doitRefuserUneCibleInconnue() {
        // Arrange
        CreerCorrespondanceCommande commande = new CreerCorrespondanceCommande(locataire, precautions.id(), "SIL-P",
                "ISO-C", new ValeurCatalogueId(UUID.randomUUID()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationCorrespondance.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    @Test
    void doitRemplacerUneCorrespondanceParUneNouvelleCible() {
        // Arrange
        Correspondance ancienne = correspondance(valeur("CONTACT"));
        ValeurCatalogue gouttelettes = valeur("GOUTTELETTES");

        // Act
        CorrespondanceId id = remplacement.traiter(new RemplacerCorrespondanceCommande(locataire, precautions.id(),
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
                new CatalogueId(UUID.randomUUID()), correspondance(valeur("CONTACT")).id(), valeur("AIR").id(),
                AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceIntrouvable.class).isThrownBy(() -> remplacement.traiter(commande));
    }

    @Test
    void doitRefuserUneNouvelleCibleInconnue() {
        // Arrange
        RemplacerCorrespondanceCommande commande = new RemplacerCorrespondanceCommande(locataire, precautions.id(),
                correspondance(valeur("CONTACT")).id(), new ValeurCatalogueId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    private ValeurCatalogue valeur(String code) {
        ValeurCatalogue valeur = CatalogueFabrique.valeur(precautions, code);
        memoire.ajouter(valeur);
        return valeur;
    }

    private Correspondance correspondance(ValeurCatalogue cible) {
        Correspondance correspondance = CatalogueFabrique.correspondance(cible, CatalogueFabrique.origine("SIL-P", "C1"));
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
