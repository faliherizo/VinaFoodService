package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CalculerPrefacturesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CreerTaxeCommande.ContenuTaxe;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirTarifOffreCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ModifierTaxeCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ValiderPrefactureCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CalculerPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.CreerTaxeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirTarifOffreGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ModifierTaxeGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.ValiderPrefactureGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ExportPrefactures;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ExporterPrefacturesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerPrefacturesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.ListerTaxesRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ExporterPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerPrefacturesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.ListerTaxesGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.TarifValidator;
import ca.vinaitsolution.vinafoodservice.locataire.application.validator.TaxeValidator;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.FichierPrefacturesVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.OffreIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PrefactureFigee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.PrefactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.TaxeIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeId;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FacturationFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.ModulesLocataireMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffreFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffresMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.PrefacturesMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RegistreLocatairesMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.TaxesMemoire;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Tarifs, taxes, calcul, validation et export des préfactures (MT-10 c, CA-1 à CA-4). */
class CommandesFacturationTest {

    private static final String PERIODE = "2026-11";
    private static final ContenuTaxe TPS = new ContenuTaxe("TPS", new BigDecimal("5"), 1, true);
    private static final ExportPrefactures TEXTE = new ExportPrefactures() {
        @Override
        public String format() {
            return "csv";
        }

        @Override
        public byte[] produire(List<PrefactureVue> prefactures) {
            return prefactures.stream().map(vue -> vue.tenant().code()).toList().toString().getBytes();
        }
    };

    private final ModulesLocataireMemoire registre = new ModulesLocataireMemoire();
    private final OffresMemoire offres = new OffresMemoire(registre);
    private final TaxesMemoire taxes = new TaxesMemoire();
    private final PrefacturesMemoire prefactures = new PrefacturesMemoire();
    private final RegistreLocatairesMemoire locataires = new RegistreLocatairesMemoire();
    private long licencesActives = 12;
    private final CalculerPrefacturesGestionnaire calcul = new CalculerPrefacturesGestionnaire(new CalculerPrefacturesGestionnaire.Sources(
            locataires, registre, offres, tenant -> licencesActives), taxes, prefactures, UUID::randomUUID);
    private final Horloge horloge = new Horloge() {
        @Override
        public Instant maintenant() {
            return Instant.EPOCH;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.EPOCH;
        }
    };
    private final ValiderPrefactureGestionnaire validation = new ValiderPrefactureGestionnaire(prefactures, horloge);
    private final DefinirTarifOffreGestionnaire tarif = new DefinirTarifOffreGestionnaire(new TarifValidator(), offres);

    private LocataireId tenantAbonne(String code) {
        LocataireId locataire = locataires.inscrire(code, true);
        registre.inscrire(locataire);
        Offre offre = OffreFabrique.offre("essentielle-" + code, Optional.empty());
        offres.ajouter(offre);
        tarif.traiter(new DefinirTarifOffreCommande(offre.id(), new BigDecimal("1000"), new BigDecimal("10"), Map.of("alerte", BigDecimal.ONE)));
        registre.enregistrer(new ModulesLocataire(locataire, Set.of()).souscrire(offre.id(), Set.of()));
        return locataire;
    }

    private List<PrefactureVue> lister() {
        return new ListerPrefacturesGestionnaire(prefactures).traiter(new ListerPrefacturesRequete(PERIODE));
    }

    @Test
    void doitRapporterChaqueMontantInvalideDuTarifSurSonChamp() {
        // Arrange
        DefinirTarifOffreCommande commande = new DefinirTarifOffreCommande(new OffreId(UUID.randomUUID()), null, new BigDecimal("-1"),
                Map.of("Alerte", BigDecimal.ONE));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> tarif.traiter(commande)).extracting(ValidationEchouee::erreurs)
                .asList().containsExactlyInAnyOrder(new ErreurChamp("abonnement", "locataire.tarif.montant-invalide"),
                        new ErreurChamp("licenceEnSus", "locataire.tarif.montant-invalide"),
                        new ErreurChamp("prixModules", "locataire.module-inconnu"));
    }

    @Test
    void doitRefuserDeTarifierUneOffreInconnue() {
        // Arrange
        DefinirTarifOffreCommande commande = new DefinirTarifOffreCommande(new OffreId(UUID.randomUUID()), BigDecimal.ONE, BigDecimal.ONE, null);

        // Act & Assert
        assertThatExceptionOfType(OffreIntrouvable.class).isThrownBy(() -> tarif.traiter(commande));
    }

    @Test
    void doitCreerModifierEtListerUneTaxe() {
        // Arrange
        TaxeId id = new CreerTaxeGestionnaire(new TaxeValidator(), taxes, UUID::randomUUID).traiter(new CreerTaxeCommande("TPS", TPS));

        // Act
        new ModifierTaxeGestionnaire(new TaxeValidator(), taxes).traiter(new ModifierTaxeCommande(id,
                new ContenuTaxe("Taxe sur les produits et services", new BigDecimal("5"), 1, false)));

        // Assert
        assertThat(new ListerTaxesGestionnaire(taxes).traiter(new ListerTaxesRequete())).containsExactly(new TaxeVue(id.valeur(), "TPS",
                "Taxe sur les produits et services", new BigDecimal("5.000"), 1, false));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDeLaTaxeEnUnePasse() {
        // Arrange
        CreerTaxeCommande commande = new CreerTaxeCommande("T", new ContenuTaxe("", null, null, null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CreerTaxeGestionnaire(new TaxeValidator(), taxes,
                UUID::randomUUID).traiter(commande)).extracting(ValidationEchouee::erreurs).asList().containsExactlyInAnyOrder(
                new ErreurChamp("code", "locataire.taxe.code-invalide"), new ErreurChamp("taux", "locataire.taxe.taux-invalide"),
                new ErreurChamp("libelle", "locataire.taxe.libelle-invalide"));
    }

    @Test
    void doitRefuserDeModifierUneTaxeInconnue() {
        // Arrange
        ModifierTaxeCommande commande = new ModifierTaxeCommande(new TaxeId(UUID.randomUUID()), new ContenuTaxe("TPS", BigDecimal.ONE, 1, true));
        ModifierTaxeGestionnaire modification = new ModifierTaxeGestionnaire(new TaxeValidator(), taxes);

        // Act & Assert
        assertThatExceptionOfType(TaxeIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRefuserUnRangAbsent() {
        // Arrange
        ModifierTaxeCommande commande = new ModifierTaxeCommande(new TaxeId(UUID.randomUUID()), new ContenuTaxe("TPS", BigDecimal.ONE, null, true));
        ModifierTaxeGestionnaire modification = new ModifierTaxeGestionnaire(new TaxeValidator(), taxes);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("ordre", "locataire.taxe.ordre-invalide")));
    }

    @Test
    void doitCalculerUnBrouillonParTenantActifAbonneAvecLesTaxesActives() {
        // Arrange
        new CreerTaxeGestionnaire(new TaxeValidator(), taxes, UUID::randomUUID).traiter(new CreerTaxeCommande("TPS", TPS));
        new CreerTaxeGestionnaire(new TaxeValidator(), taxes, UUID::randomUUID).traiter(new CreerTaxeCommande("INACTIVE",
                new ContenuTaxe("Inactive", BigDecimal.TEN, 0, false)));
        tenantAbonne("cisss");
        locataires.inscrire("sans-offre", true);
        registre.inscrire(locataires.inscrire("suspendu", false));

        // Act
        int calculees = calcul.traiter(new CalculerPrefacturesCommande(PERIODE));

        // Assert
        assertThat(calculees).isEqualTo(1);
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.tenant().code()).isEqualTo("cisss");
            assertThat(vue.lignes()).extracting(PrefactureVue.LigneVue::type).containsExactly("ABONNEMENT", "LICENCES_EN_SUS",
                    "MODULE_OPTIONNEL");
            assertThat(vue.taxes()).extracting(PrefactureVue.TaxeLigneVue::code).containsExactly("TPS");
            assertThat(vue.totaux().total()).isEqualByComparingTo("1072.05");
        });
    }

    @Test
    void doitRecalculerUnBrouillonEtLaisserUnePrefactureValideeIntacte() {
        // Arrange
        tenantAbonne("cisss");
        LocataireId valide = tenantAbonne("valide");
        calcul.traiter(new CalculerPrefacturesCommande(PERIODE));
        validation.traiter(new ValiderPrefactureCommande(prefactures.chargerPour(valide, FacturationFabrique.NOVEMBRE).orElseThrow().id(),
                new Acteur("operatrice")));
        licencesActives = 10;

        // Act
        int calculees = calcul.traiter(new CalculerPrefacturesCommande(PERIODE));

        // Assert
        assertThat(calculees).isEqualTo(1);
        assertThat(lister()).extracting(vue -> vue.tenant().code(), vue -> vue.totaux().total().toPlainString(),
                vue -> vue.validation().map(PrefactureVue.ValidationVue::par).orElse("brouillon"))
                .containsExactly(tuple("cisss", "1001.00", "brouillon"),
                        tuple("valide", "1021.00", "operatrice"));
    }

    @Test
    void doitParcourirToutesLesPagesDuRegistre() {
        // Arrange
        locataires.inscrireActifs(101);
        tenantAbonne("dernier");

        // Act
        int calculees = calcul.traiter(new CalculerPrefacturesCommande(PERIODE));

        // Assert
        assertThat(calculees).isEqualTo(1);
    }

    @Test
    void doitRefuserUnePeriodeInvalide() {
        // Arrange
        CalculerPrefacturesCommande commande = new CalculerPrefacturesCommande("2026-13");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calcul.traiter(commande));
    }

    @Test
    void doitRefuserUneRevalidation() {
        // Arrange
        Prefacture prefacture = FacturationFabrique.brouillon(UUID.randomUUID(), FacturationFabrique.NOVEMBRE);
        prefacture.valider("operatrice", Instant.EPOCH);
        prefactures.enregistrer(prefacture);
        ValiderPrefactureCommande commande = new ValiderPrefactureCommande(prefacture.id(), new Acteur("autre"));

        // Act & Assert
        assertThatExceptionOfType(PrefactureFigee.class).isThrownBy(() -> validation.traiter(commande));
    }

    @Test
    void doitRefuserDeValiderUnePrefactureInconnue() {
        // Arrange
        ValiderPrefactureCommande commande = new ValiderPrefactureCommande(new PrefactureId(UUID.randomUUID()), new Acteur("operatrice"));

        // Act & Assert
        assertThatExceptionOfType(PrefactureIntrouvable.class).isThrownBy(() -> validation.traiter(commande));
    }

    @Test
    void doitExporterLesSeulesPrefacturesValidees() {
        // Arrange
        tenantAbonne("brouillon");
        LocataireId valide = tenantAbonne("valide");
        calcul.traiter(new CalculerPrefacturesCommande(PERIODE));
        validation.traiter(new ValiderPrefactureCommande(prefactures.chargerPour(valide, FacturationFabrique.NOVEMBRE).orElseThrow().id(),
                new Acteur("operatrice")));

        // Act
        FichierPrefacturesVue fichier = new ExporterPrefacturesGestionnaire(prefactures, List.of(TEXTE))
                .traiter(new ExporterPrefacturesRequete(PERIODE, "csv")).orElseThrow();

        // Assert
        assertThat(fichier.nom()).isEqualTo("prefactures-2026-11");
        assertThat(new String(fichier.contenu())).isEqualTo("[valide]");
    }

    @Test
    void doitRefuserUnFormatDExportInconnu() {
        // Arrange
        ExporterPrefacturesGestionnaire export = new ExporterPrefacturesGestionnaire(prefactures, List.of(TEXTE));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> export.traiter(new ExporterPrefacturesRequete(PERIODE, "pdf")))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("format", "locataire.prefacture.format-invalide")));
    }

    @Test
    void doitIgnorerUnModuleOptionnelDesactive() {
        // Arrange
        LocataireId locataire = tenantAbonne("cisss");
        registre.enregistrer(registre.charger(locataire).orElseThrow().avecInactifs(Set.of(new CodeModule("alerte"))));

        // Act
        calcul.traiter(new CalculerPrefacturesCommande(PERIODE));

        // Assert
        assertThat(lister()).singleElement().extracting(vue -> vue.lignes().size()).isEqualTo(2);
    }
}
