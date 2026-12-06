package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantite;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantites;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports du module production, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface RegistresProductionContrat {

    ProductionRepository productions();

    SurplusRepository surplus();

    PerteRepository pertes();

    ParametresProductionRepository parametres();

    JourneeLecture journee();

    RegistresLecture registres();

    ParametresProductionLecture lectureParametres();

    @Test
    default void doitRelireUneProductionDuJourDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = ProductionFabrique.site();
        Production production = ProductionFabrique.production(locataire, ProductionFabrique.repas(site, ProductionFabrique.typeRepas()),
                ProductionFabrique.recette(), quantites("60.000", "62", "50"));
        productions().enregistrer(production);

        // Act
        List<Production> relues = productions().duJour(locataire, site, JOUR);

        // Assert
        assertThat(relues).containsExactly(production);
        assertThat(productions().duJour(new LocataireId(UUID.randomUUID()), site, JOUR)).isEmpty();
        assertThat(productions().duJour(locataire, site, JOUR.plusDays(1))).isEmpty();
    }

    @Test
    default void doitCorrigerLaProductionDuMemeRepasEtDuMemeMetsEnGardantSonIdentifiant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Repas repas = ProductionFabrique.repas(ProductionFabrique.site(), ProductionFabrique.typeRepas());
        Production premiere = ProductionFabrique.production(locataire, repas, ProductionFabrique.recette(), quantites("60", null, null));
        productions().enregistrer(premiere);
        Production seconde = new Production(new ProductionId(UUID.randomUUID()), locataire, premiere.mets(), quantites("60", "80", null),
                Optional.of(new Motif("Arrivée d'une équipe")), ProductionFabrique.saisie());

        // Act
        productions().enregistrer(seconde);

        // Assert
        assertThat(productions().duJour(locataire, repas.site(), JOUR)).singleElement().satisfies(relue -> {
            assertThat(relue.id()).isEqualTo(premiere.id());
            assertThat(relue.quantites()).isEqualTo(seconde.quantites());
            assertThat(relue.motifEcart()).isEqualTo(seconde.motifEcart());
        });
    }

    @Test
    default void doitLireLaJourneeEnVuesAvecEcartEtEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Repas repas = ProductionFabrique.repas(ProductionFabrique.site(), ProductionFabrique.typeRepas());
        Production production = ProductionFabrique.production(locataire, repas, ProductionFabrique.recette(), quantites("60", "62", "50"));
        productions().enregistrer(production);

        // Act
        List<ProductionVue> vues = journee().productions(locataire, repas.site(), JOUR);

        // Assert
        assertThat(vues).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(production.id().valeur());
            assertThat(vue.typeRepasId()).isEqualTo(repas.type().valeur());
            assertThat(vue.nomMets()).isEqualTo("Poulet à la crème");
            assertThat(vue.quantites().planifiee()).isEqualByComparingTo("60");
            assertThat(vue.quantites().ecartPourcentage()).contains(new BigDecimal("3.3"));
            assertThat(vue.quantites().etat()).isEqualTo("SERVI");
            assertThat(vue.saisiePar()).isEqualTo(CHEF.sujet());
            assertThat(vue.motifEcart()).isEmpty();
        });
    }

    @Test
    default void doitListerLesSurplusEncoreUtilisablesParDateLimite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Repas repas = ProductionFabrique.repas(ProductionFabrique.site(), ProductionFabrique.typeRepas());
        Production production = ProductionFabrique.production(locataire, repas, ProductionFabrique.recette(), quantites("60", "62", null));
        productions().enregistrer(production);
        Surplus lointain = surplusJusquA(locataire, repas, 5, Optional.of(production.id()));
        Surplus proche = surplusJusquA(locataire, repas, 1, Optional.empty());
        surplus().ajouter(lointain);
        surplus().ajouter(proche);
        surplus().ajouter(surplusJusquA(locataire, new Repas(repas.site(), JOUR.minusDays(3), repas.type()), 1, Optional.empty()));
        surplus().ajouter(surplusJusquA(locataire, new Repas(repas.site(), JOUR.plusDays(1), repas.type()), 1, Optional.empty()));

        // Act
        Page<SurplusVue> utilisables = registres().surplus(locataire, repas.site(), JOUR, new Pagination(1, 20));

        // Assert
        assertThat(utilisables.total()).isEqualTo(2);
        assertThat(utilisables.elements()).extracting(SurplusVue::id).containsExactly(proche.id().valeur(), lointain.id().valeur());
        assertThat(utilisables.elements().get(1)).satisfies(vue -> {
            assertThat(vue.productionId()).contains(production.id().valeur());
            assertThat(vue.mets().portions()).isEqualByComparingTo("12");
            assertThat(vue.conservation().nomLieu()).isEqualTo("Chambre froide");
            assertThat(vue.repas().typeRepasId()).isEqualTo(repas.type().valeur());
            assertThat(vue.reemploi()).isEqualTo("AUCUN_PROPOSE");
        });
    }

    @Test
    default void doitPaginerLesSurplus() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Repas repas = ProductionFabrique.repas(ProductionFabrique.site(), ProductionFabrique.typeRepas());
        Surplus troisieme = surplusJusquA(locataire, repas, 3, Optional.empty());
        surplus().ajouter(surplusJusquA(locataire, repas, 1, Optional.empty()));
        surplus().ajouter(surplusJusquA(locataire, repas, 2, Optional.empty()));
        surplus().ajouter(troisieme);

        // Act
        Page<SurplusVue> seconde = registres().surplus(locataire, repas.site(), JOUR, new Pagination(2, 2));

        // Assert
        assertThat(seconde.total()).isEqualTo(3);
        assertThat(seconde.elements()).extracting(SurplusVue::id).containsExactly(troisieme.id().valeur());
    }

    @Test
    default void doitRelireUnePerteComplete() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Perte denree = ProductionFabrique.perteDenree(locataire, ProductionFabrique.site(), "1.5");
        Perte perte = new Perte(denree.id(), locataire, denree.constat(), new Perte.Classement(denree.classement().categorie(),
                denree.classement().cause(), Optional.of(new LieuId(UUID.randomUUID())), Optional.of(new Commentaire("Bac oublié"))),
                new Perte.Evaluation(Optional.of(new Valorisation(new BigDecimal("4.5"), true)), true), Optional.empty(),
                ProductionFabrique.saisie());
        pertes().ajouter(perte);

        // Act
        Optional<Perte> relue = pertes().parId(locataire, perte.id());

        // Assert
        assertThat(relue).contains(perte);
        assertThat(pertes().parId(new LocataireId(UUID.randomUUID()), perte.id())).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondeCorrectionDeLaMemePerte() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Perte perte = ProductionFabrique.perteMets(locataire, ProductionFabrique.site(), "3");
        pertes().ajouter(perte);
        pertes().ajouter(correction(perte, "2"));
        Perte seconde = correction(perte, "1");

        // Act & Assert
        assertThatExceptionOfType(PerteDejaCorrigee.class).isThrownBy(() -> pertes().ajouter(seconde));
    }

    @Test
    default void doitSavoirQuUnePerteEstCorrigee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Perte perte = ProductionFabrique.perteMets(locataire, ProductionFabrique.site(), "3");
        pertes().ajouter(perte);
        boolean avant = pertes().estCorrigee(locataire, perte.id());
        pertes().ajouter(correction(perte, "0"));

        // Act
        boolean apres = pertes().estCorrigee(locataire, perte.id());

        // Assert
        assertThat(avant).isFalse();
        assertThat(apres).isTrue();
    }

    @Test
    default void doitListerLesPertesEnVigueurDeLaPeriodeRecentesDAbord() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = ProductionFabrique.site();
        Perte corrigee = avecSaisie(ProductionFabrique.perteMets(locataire, site, "3"), 0);
        Perte denree = avecSaisie(ProductionFabrique.perteDenree(locataire, site, "1.5"), 1);
        pertes().ajouter(corrigee);
        pertes().ajouter(denree);
        Perte correction = avecSaisie(correction(corrigee, "2"), 2);
        pertes().ajouter(correction);
        pertes().ajouter(ProductionFabrique.perteDenree(locataire, ProductionFabrique.site(), "1"));

        // Act
        Page<PerteVue> enVigueur = registres().pertes(locataire, new CriteresPertes(site, JOUR, JOUR), new Pagination(1, 20));

        // Assert
        assertThat(enVigueur.total()).isEqualTo(2);
        assertThat(enVigueur.elements()).extracting(PerteVue::id).containsExactly(correction.id().valeur(), denree.id().valeur());
        assertThat(enVigueur.elements().get(0)).satisfies(vue -> {
            assertThat(vue.correction()).contains(new PerteVue.Correction(corrigee.id().valeur(), "Erreur de saisie"));
            assertThat(vue.constat().quantite()).isEqualByComparingTo("2");
            assertThat(vue.constat().objet().nature()).isEqualTo("METS");
            assertThat(vue.evaluation().valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("9.60"));
        });
        assertThat(enVigueur.elements().get(1).constat().uniteId()).isPresent();
        assertThat(registres().pertes(locataire, new CriteresPertes(site, JOUR.plusDays(1), JOUR.plusDays(2)), new Pagination(1, 20))
                .elements()).isEmpty();
    }

    @Test
    default void doitNAvoirAucunParametreAvantLaPremiereEcriture() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        Optional<ParametresProduction> charges = parametres().charger(locataire);

        // Assert
        assertThat(charges).isEmpty();
        assertThat(lectureParametres().parametres(locataire)).isEmpty();
    }

    @Test
    default void doitEcrireLesParametresSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresProduction.parDefaut(locataire), 15, VersionAgregat.INITIALE), VersionAgregat.INITIALE);
        ParametresProduction relus = parametres().charger(locataire).orElseThrow();
        ParametresProduction seconds = remplaces(relus, 20, new VersionAgregat(1));

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        assertThat(lectureParametres().parametres(locataire)).contains(new ParametresProductionVue(20, 3, 2));
        assertThat(parametres().charger(locataire)).hasValueSatisfying(charges -> {
            assertThat(charges.reglage().seuil()).isEqualTo(new SeuilEcart(20));
            assertThat(charges.revision().auteur()).contains(CHEF);
        });
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresProduction.parDefaut(locataire), 15, VersionAgregat.INITIALE), VersionAgregat.INITIALE);
        ParametresProduction concurrents = remplaces(ParametresProduction.parDefaut(locataire), 25, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUneMiseAJourDeParametresJamaisEcrits() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresProduction perimes = new ParametresProduction(locataire, ParametresProduction.parDefaut(locataire).reglage(),
                ParametresProduction.parDefaut(locataire).revision().succeder(new Modification(VersionAgregat.INITIALE, CHEF, Instant.EPOCH))
                        .succeder(new Modification(new VersionAgregat(1), CHEF, Instant.EPOCH)));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(perimes, new VersionAgregat(1)));
    }

    private static Surplus surplusJusquA(LocataireId locataire, Repas repas, int jours, Optional<ProductionId> production) {
        return new Surplus(new SurplusId(UUID.randomUUID()), locataire, new Surplus.Mets(repas, ProductionFabrique.recette(), "Poulet"),
                quantite("12"), new Surplus.Conservation(repas.jour().plusDays(jours), new LieuId(UUID.randomUUID()), "Chambre froide"),
                production, ProductionFabrique.saisie());
    }

    private static Perte correction(Perte perte, String quantite) {
        return perte.corrigee(new PerteId(UUID.randomUUID()), new Perte.Rectification(quantite(quantite), perte.classement().categorie(),
                perte.classement().cause(), new Motif("Erreur de saisie")), perte.evaluation(), ProductionFabrique.saisie());
    }

    private static Perte avecSaisie(Perte perte, int minutes) {
        return new Perte(perte.id(), perte.locataire(), perte.constat(), perte.classement(), perte.evaluation(), perte.correction(),
                new Saisie(CHEF, ProductionFabrique.saisie().le().plusSeconds(60L * minutes)));
    }

    private static ParametresProduction remplaces(ParametresProduction parametres, int seuil, VersionAgregat versionLue) {
        parametres.remplacer(new ParametresProduction.Reglage(new SeuilEcart(seuil), new DureeConservation(3)),
                new Modification(versionLue, CHEF, ProductionFabrique.saisie().le()));
        return parametres;
    }
}
