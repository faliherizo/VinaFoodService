package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RemplacerParametresCoutCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.RemplacerParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.CoutPrevisionnelRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireParametresCoutRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.VariantesMetsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.CoutPrevisionnelGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireParametresCoutGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.VariantesMetsGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariantesValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutPrevisionnelVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.GabaritMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategiesCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePopularite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ParametresCoutMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Coûts des menus sur doublures (VF-89, EF-11, ADR 0204) : variante servie composée, contrôlée et chiffrée ; coût par convive pondéré
 * par la popularité ; stratégie retenue par le tenant ; variantes servables des mets.
 */
class CoutsMenusApplicationTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur UN_SITE = permission -> Optional.of(Set.of(UUID.randomUUID()));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final PopularitesMenuFixes popularites = new PopularitesMenuFixes();
    private final ParametresCoutMemoire parametres = new ParametresCoutMemoire();
    private final RegistreCoutConvive registre = new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales(),
            new PolitiqueCoutConvivePopularite()));
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID plat = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "PLAT", true);
    private final UUID dessert = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "DESSERT", true);
    private final RecetteId saute = bottin.mets("Sauté de protéines", plat);
    private final RecetteId tarte = bottin.mets("Tarte", dessert);
    private final UUID poulet = UUID.randomUUID();
    private final UUID lait = UUID.randomUUID();
    private final VarianteServie auLait = new VarianteServie(new TreeMap<>(Map.of(1, lait)));
    private final RepasDuCycle repas = new RepasDuCycle(1, new TypeRepasId(diner));
    private final CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");

    CoutsMenusApplicationTest() {
        bottin.gabarit(saute, 1, poulet, lait);
        cycles.ajouter(cycle);
    }

    @Test
    void doitComposerUnRepasAvecLaVarianteServieEtLaTracer() {
        // Act
        composition().traiter(composer(List.of(substitution(1, lait))));

        // Assert
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().variantes(repas).de(saute)).isEqualTo(auLait);
        assertThat(cycles.modifications(locataire, cycle.id(), new Pagination(1, 10)).elements()).singleElement()
                .extracting(ModificationMenuVue::choix)
                .satisfies(choix -> assertThat(choix.variantesApres()).isEqualTo(Map.of(saute.valeur(), Map.of(1, lait))));
    }

    @Test
    void doitServirTelQuePrevuUneVarianteSansSubstitution() {
        // Act
        composition().traiter(composer(List.of()));

        // Assert
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().variantes(repas)).isEqualTo(VariantesRepas.AUCUNE);
    }

    @Test
    void doitRefuserUneVarianteQueLaVersionActiveNePrevoitPas() {
        // Arrange
        ComposerRepasCommande commande = composer(List.of(substitution(1, UUID.randomUUID())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("variantes[0].substitutions", VariantesValidation.NON_PREVUE));
    }

    @Test
    void doitNommerChaqueVarianteMalSaisie() {
        // Arrange
        List<ComposerRepasCommande.VarianteSaisie> saisies = Arrays.asList(
                new ComposerRepasCommande.VarianteSaisie(saute.valeur(), List.of(substitution(1, lait))),
                new ComposerRepasCommande.VarianteSaisie(saute.valeur(), List.of(substitution(1, lait))),
                new ComposerRepasCommande.VarianteSaisie(UUID.randomUUID(), List.of()),
                null,
                new ComposerRepasCommande.VarianteSaisie(null, List.of()),
                new ComposerRepasCommande.VarianteSaisie(tarte.valeur(), Arrays.asList(substitution(1, lait), substitution(1, poulet))));
        ComposerRepasCommande commande = commande(saisies);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).containsExactly(
                        new ErreurChamp("variantes", VariantesValidation.EN_DOUBLE),
                        new ErreurChamp("variantes[2].recetteId", CycleMenus.VARIANTE_METS_ABSENT),
                        new ErreurChamp("variantes[3].recetteId", CycleMenus.VARIANTE_METS_ABSENT),
                        new ErreurChamp("variantes[4].recetteId", CycleMenus.VARIANTE_METS_ABSENT),
                        new ErreurChamp("variantes[5].substitutions", VarianteServie.INVALIDE));
    }

    @Test
    void doitRefuserDEntreePlusDeVariantesQueDeMetsPossibles() {
        // Arrange
        List<ComposerRepasCommande.VarianteSaisie> saisies = IntStream.rangeClosed(0, ChoixRepas.MAXIMUM)
                .mapToObj(rang -> new ComposerRepasCommande.VarianteSaisie(saute.valeur(), List.of(substitution(1, lait)))).toList();
        ComposerRepasCommande commande = commande(saisies);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("variantes", VariantesValidation.TROP_NOMBREUSES));
    }

    @Test
    void doitNeLireAucuneVarianteQuandLesChoixSontRefuses() {
        // Arrange
        List<UUID> choix = IntStream.rangeClosed(0, ChoixRepas.MAXIMUM).mapToObj(rang -> UUID.randomUUID()).toList();
        ComposerRepasCommande commande = new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(1, diner, choix,
                List.of(new ComposerRepasCommande.VarianteSaisie(choix.getFirst(), List.of(substitution(1, lait))))), Optional.empty(),
                VersionAgregat.INITIALE, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .noneMatch(erreur -> erreur.champ().startsWith("variantes"));
    }

    @Test
    void doitRefuserDesSubstitutionsAbsentesOuTropNombreuses() {
        // Arrange
        List<ComposerRepasCommande.SubstitutionSaisie> tropNombreuses = IntStream.rangeClosed(1, VarianteServie.CHOIX_MAX + 1)
                .mapToObj(rang -> substitution(rang, lait)).toList();
        ComposerRepasCommande commande = commande(Arrays.asList(new ComposerRepasCommande.VarianteSaisie(saute.valeur(), null),
                new ComposerRepasCommande.VarianteSaisie(tarte.valeur(), tropNombreuses)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("variantes[0].substitutions", "variantes[1].substitutions");
    }

    @ParameterizedTest(name = "{index}")
    @ValueSource(ints = {0, 1, 2, 3})
    void doitRefuserUneSubstitutionHorsBornes(int cas) {
        // Arrange
        List<List<ComposerRepasCommande.SubstitutionSaisie>> horsBornes = List.of(Collections.singletonList(null),
                List.of(new ComposerRepasCommande.SubstitutionSaisie(null, lait)), List.of(substitution(0, lait)),
                List.of(new ComposerRepasCommande.SubstitutionSaisie(2, null)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition().traiter(composer(horsBornes.get(cas))))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("variantes[0].substitutions");
    }

    @Test
    void doitChiffrerLeMetsServiEnVarianteEtNommerUneVarianteDevenueNonPrevue() {
        // Arrange
        RecetteId pate = bottin.mets("Pâté", plat);
        VarianteServie retiree = new VarianteServie(new TreeMap<>(Map.of(1, UUID.randomUUID())));
        bottin.coutVariante(new MetsServi(saute, auLait), "2.00", false);
        bottin.cout(tarte, "1.00", false, Optional.empty());
        composerSansValider(new RepasDuCycle(1, new TypeRepasId(diner)), List.of(saute, tarte), Map.of(saute, auLait));
        composerSansValider(new RepasDuCycle(2, new TypeRepasId(diner)), List.of(pate), Map.of(pate, retiree));

        // Act
        CoutPrevisionnelVue vue = cout(TOUT_LE_TENANT).traiter(requete()).orElseThrow();

        // Assert
        assertThat(vue.chiffres().couts()).containsOnlyKeys(new MetsServi(saute, auLait), MetsServi.prevu(tarte));
        assertThat(vue.chiffres().variantesNonPrevues()).containsExactly(new MetsServi(pate, retiree));
        assertThat(vue.cout().jours().get(1).arrondi()).isEqualByComparingTo("1.50");
        assertThat(vue.cout().metsIncomplets()).containsExactly(pate);
        assertThat(vue.strategie()).isEqualTo(new CoutPrevisionnelVue.Strategie("parts-egales", "parts-egales"));
        assertThat(popularites.lectures()).isZero();
    }

    @Test
    void doitPondererParLaPopulariteQuandLeTenantLaRetient() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        popularites.fixer(new TypeRepasId(diner), Map.of(new TypePlatId(plat), new BigDecimal("75"), new TypePlatId(dessert),
                new BigDecimal("25")));
        bottin.cout(saute, "6.00", false, Optional.empty());
        bottin.cout(tarte, "2.00", false, Optional.empty());
        composerSansValider(repas, List.of(saute, tarte), Map.of());
        composerSansValider(new RepasDuCycle(2, new TypeRepasId(UUID.randomUUID())), List.of(saute, tarte), Map.of());

        // Act
        CoutPrevisionnelVue vue = cout(TOUT_LE_TENANT).traiter(requete()).orElseThrow();

        // Assert
        assertThat(vue.strategie().appliquee()).isEqualTo(PolitiqueCoutConvivePopularite.CODE);
        assertThat(vue.cout().repas().get(repas).montant().exact()).isEqualByComparingTo("5");
        assertThat(vue.cout().repasPonderes(Ponderation.POPULARITE)).isEqualTo(1);
        assertThat(vue.cout().repasPonderes(Ponderation.PARTS_EGALES)).isEqualTo(1);
    }

    @Test
    void doitChiffrerSousLaPopulariteUnCycleQuiNeSertAucunMets() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);

        // Act
        CoutPrevisionnelVue vue = cout(TOUT_LE_TENANT).traiter(requete()).orElseThrow();

        // Assert
        assertThat(vue.strategie().appliquee()).isEqualTo(PolitiqueCoutConvivePopularite.CODE);
        assertThat(vue.cout().repas()).isEmpty();
    }

    @Test
    void doitRevenirAuxPartsEgalesQuandLaPopulariteEstimeeNePublieAucunePart() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        bottin.cout(saute, "6.00", false, Optional.empty());
        bottin.cout(tarte, "2.00", false, Optional.empty());
        composerSansValider(repas, List.of(saute, tarte), Map.of());
        PopularitesMenu sansPart = (locataireLu, site, demandes) -> demandes.stream().map(demande -> new PopulariteRepasVue(
                demande.repas(), demande.jour(), new PopulariteRepasVue.Estimation(true, false, 12), Map.of(), List.of())).toList();
        CoutPrevisionnelGestionnaire gestionnaire = new CoutPrevisionnelGestionnaire(new AccesLectureCycle(
                new CycleMenusLectureMemoire(cycles), TOUT_LE_TENANT), new CoutPrevisionnelGestionnaire.Sources(bottin, bottin,
                new PopularitesDuCycle(sansPart)), new CoutPrevisionnelGestionnaire.Strategies(parametres, registre), horloge);

        // Act
        CoutPrevisionnelVue vue = gestionnaire.traiter(requete()).orElseThrow();

        // Assert
        assertThat(vue.cout().repas().get(repas).montant().exact()).isEqualByComparingTo("4");
        assertThat(vue.cout().repasPonderes(Ponderation.PARTS_EGALES)).isEqualTo(1);
    }

    @Test
    void doitAppliquerLesPartsEgalesQuandLaStrategieRetenueNEstPlusOfferte() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RegistreCoutConvive restreint = new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales()));
        composerSansValider(repas, List.of(saute), Map.of());

        // Act
        CoutPrevisionnelVue vue = cout(TOUT_LE_TENANT, restreint).traiter(requete()).orElseThrow();

        // Assert
        assertThat(vue.strategie()).isEqualTo(new CoutPrevisionnelVue.Strategie(PolitiqueCoutConvivePopularite.CODE, "parts-egales"));
    }

    @Test
    void doitPublierLesPartsEgalesCommeAppliqueesQuandLaStrategieRetenueNEstPlusOfferte() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RegistreCoutConvive restreint = new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales()));

        // Act
        StrategiesCoutVue lue = new LireParametresCoutGestionnaire(parametres, restreint).traiter(new LireParametresCoutRequete(locataire));

        // Assert
        assertThat(lue.appliquee()).isEqualTo("parts-egales");
        assertThat(lue.offertes()).containsExactly("parts-egales");
    }

    @Test
    void doitRemplacerLaStrategieSurLaVersionLueEtLaRelire() {
        // Act
        long version = remplacement(TOUT_LE_TENANT).traiter(new RemplacerParametresCoutCommande(locataire,
                PolitiqueCoutConvivePopularite.CODE, VersionAgregat.INITIALE, CompositionFabrique.CHEF)).version();

        // Assert
        assertThat(version).isEqualTo(1);
        assertThat(new LireParametresCoutGestionnaire(parametres, registre).traiter(new LireParametresCoutRequete(locataire)))
                .satisfies(lue -> assertThat(lue.retenue().strategie()).isEqualTo(PolitiqueCoutConvivePopularite.CODE))
                .satisfies(lue -> assertThat(lue.offertes()).containsExactly("parts-egales", "popularite-observee"));
    }

    @Test
    void doitRefuserUneStrategieInconnue() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RemplacerParametresCoutCommande inconnue = remplacerPar("au-hasard", new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement(TOUT_LE_TENANT).traiter(inconnue))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("strategie", RemplacerParametresCoutGestionnaire.STRATEGIE_INCONNUE));
    }

    @Test
    void doitRefuserUneStrategieAbsente() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RemplacerParametresCoutCommande absente = remplacerPar(null, new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement(TOUT_LE_TENANT).traiter(absente));
    }

    @Test
    void doitRefuserUneVersionDepasseeDesParametres() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RemplacerParametresCoutCommande depassee = remplacerPar("parts-egales", VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> remplacement(TOUT_LE_TENANT).traiter(depassee));
    }

    @Test
    void doitRefuserLeRemplacementSousUnePorteeRestreinte() {
        // Arrange
        retenir(PolitiqueCoutConvivePopularite.CODE);
        RemplacerParametresCoutCommande commande = remplacerPar("parts-egales", new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ParametrageHorsPortee.class).isThrownBy(() -> remplacement(UN_SITE).traiter(commande));
    }

    private RemplacerParametresCoutCommande remplacerPar(String strategie, VersionAgregat versionLue) {
        return new RemplacerParametresCoutCommande(locataire, strategie, versionLue, CompositionFabrique.CHEF);
    }

    @Test
    void doitRendreLesGabaritsDansLOrdreDemandeSansLesMetsQuiNEnSontPas() {
        // Arrange
        RecetteId autre = bottin.mets("Autre gabarit", plat);
        bottin.gabarit(autre, 2, poulet);

        // Act
        List<GabaritMetsVue> gabarits = new VariantesMetsGestionnaire(bottin).traiter(new VariantesMetsRequete(locataire,
                List.of(autre.valeur(), tarte.valeur(), saute.valeur())));

        // Assert
        assertThat(gabarits).extracting(GabaritMetsVue::recetteId).containsExactly(autre.valeur(), saute.valeur());
    }

    @ParameterizedTest(name = "{index}")
    @ValueSource(ints = {0, ChoixRepas.MAXIMUM + 1})
    void doitRefuserUneSelectionDeMetsVideOuTropGrande(int nombre) {
        // Arrange
        VariantesMetsGestionnaire gestionnaire = new VariantesMetsGestionnaire(bottin);
        List<UUID> recettes = IntStream.range(0, nombre).mapToObj(rang -> UUID.randomUUID()).toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(new VariantesMetsRequete(locataire,
                        recettes)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recetteId", VariantesMetsGestionnaire.SELECTION_INVALIDE));
    }

    @Test
    void doitRefuserUneSelectionDeMetsIncomplete() {
        // Arrange
        VariantesMetsGestionnaire gestionnaire = new VariantesMetsGestionnaire(bottin);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(new VariantesMetsRequete(locataire,
                Collections.singletonList(null))));
    }

    private ComposerRepasGestionnaire composition() {
        return new ComposerRepasGestionnaire(new AccesCycle(cycles, TOUT_LE_TENANT), new RepasValidation(bottin, bottin,
                new VariantesValidation(bottin)), horloge);
    }

    private CoutPrevisionnelGestionnaire cout(PorteeUtilisateur portee) {
        return cout(portee, registre);
    }

    private CoutPrevisionnelGestionnaire cout(PorteeUtilisateur portee, RegistreCoutConvive strategies) {
        return new CoutPrevisionnelGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee),
                new CoutPrevisionnelGestionnaire.Sources(bottin, bottin, new PopularitesDuCycle(popularites)),
                new CoutPrevisionnelGestionnaire.Strategies(parametres, strategies), horloge);
    }

    private RemplacerParametresCoutGestionnaire remplacement(PorteeUtilisateur portee) {
        return new RemplacerParametresCoutGestionnaire(parametres, registre, new RemplacerParametresCoutGestionnaire.Services(portee,
                horloge));
    }

    private void retenir(String strategie) {
        remplacement(TOUT_LE_TENANT).traiter(new RemplacerParametresCoutCommande(locataire, strategie, VersionAgregat.INITIALE,
                CompositionFabrique.CHEF));
    }

    private CoutPrevisionnelRequete requete() {
        return new CoutPrevisionnelRequete(locataire, cycle.id(), Optional.empty());
    }

    /** Compose un repas sans validation (une variante peut ne plus être prévue depuis), sur la version courante. */
    private void composerSansValider(RepasDuCycle repasDuCycle, List<RecetteId> choix, Map<RecetteId, VarianteServie> variantes) {
        CycleMenus courant = cycles.charger(locataire, cycle.id()).orElseThrow();
        long version = courant.revision().version().numero();
        courant.composer(repasDuCycle, new CycleMenus.Composition(new ChoixRepas(choix), new VariantesRepas(variantes)), Optional.empty(),
                CompositionFabrique.modification(version, CompositionFabrique.CHEF));
        cycles.enregistrer(courant, new VersionAgregat(version));
    }

    private ComposerRepasCommande composer(List<ComposerRepasCommande.SubstitutionSaisie> substitutions) {
        return commande(List.of(new ComposerRepasCommande.VarianteSaisie(saute.valeur(), substitutions)));
    }

    private ComposerRepasCommande commande(List<ComposerRepasCommande.VarianteSaisie> variantes) {
        return new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(1, diner, List.of(saute.valeur(),
                tarte.valeur()), variantes), Optional.empty(), VersionAgregat.INITIALE, CompositionFabrique.CHEF);
    }

    private static ComposerRepasCommande.SubstitutionSaisie substitution(int rang, UUID denree) {
        return new ComposerRepasCommande.SubstitutionSaisie(rang, denree);
    }
}
