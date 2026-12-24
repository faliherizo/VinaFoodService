package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.PopularitesCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ControlerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.PopularitesCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariantesValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopularitesCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Popularité prévue dans la composition des menus, sur doublures (VF-17, EF-24 ; ADR 0126) : la grille lit la popularité de chaque
 * mets à la prochaine date où son repas sera servi ; le contrôle ne la demande à la prévision que si une règle la lit, et la règle
 * {@code popularite-minimale} signale le mets délaissé.
 *
 * <p>Cycle de 7 jours commencé le 2 novembre 2026 ; au dîner du jour 1, un pâté (plat principal), une tarte (dessert) et du pain
 * sans type ; la prévision attend 80 % de plats principaux et 20 % de desserts au dîner.
 */
class PopulariteMenuTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur HORS_PORTEE = permission -> Optional.of(Set.of(UUID.randomUUID()));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID plat = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "PLAT", true);
    private final UUID dessert = bottin.reference(ReferencesMenu.Usage.TYPES_PLAT, "DESSERT", true);
    private final RecetteId pate = bottin.mets("Pâté chinois", plat);
    private final RecetteId tarte = bottin.mets("Tarte au sucre", dessert);
    private final RecetteId pain = bottin.mets("Pain de ménage", null);
    private final PopularitesMenuFixes prevues = new PopularitesMenuFixes().fixer(new TypeRepasId(diner),
            Map.of(new TypePlatId(plat), new BigDecimal("80.0"), new TypePlatId(dessert), new BigDecimal("20.0")));
    private final CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");

    private PopularitesCycleGestionnaire grille(PorteeUtilisateur portee) {
        return new PopularitesCycleGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), portee), bottin,
                new PopularitesDuCycle(prevues), horloge);
    }

    private ControlerCycleGestionnaire controle() {
        return new ControlerCycleGestionnaire(new AccesLectureCycle(new CycleMenusLectureMemoire(cycles), TOUT_LE_TENANT),
                ApplicationComposition.controles(regles, new ClassementMetsRepositoryMemoire(), bottin, prevues), horloge);
    }

    @Test
    void doitPrevoirLaPopulariteDeChaqueMetsALaDateOuSonRepasSeraServi() {
        // Arrange
        composer(List.of(pate, tarte, pain));

        // Act
        Optional<PopularitesCycleVue> vue = grille(TOUT_LE_TENANT).traiter(new PopularitesCycleRequete(locataire, cycle.id(),
                Optional.empty()));

        // Assert
        PopularitesCycleVue.Repas repas = vue.orElseThrow().repas().getFirst();
        assertThat(vue.orElseThrow().date()).isEqualTo(LocalDate.parse("2026-11-02"));
        assertThat(repas.popularite().dateReference()).isEqualTo(LocalDate.parse("2026-11-02"));
        assertThat(repas.mets()).extracting(PopularitesCycleVue.Mets::recetteId, PopularitesCycleVue.Mets::typePlatId,
                mets -> mets.popularite().map(BigDecimal::toPlainString)).containsExactly(
                tuple(pate.valeur(), Optional.of(plat), Optional.of("80.0")), tuple(tarte.valeur(), Optional.of(dessert), Optional.of("20.0")),
                tuple(pain.valeur(), Optional.empty(), Optional.empty()));
    }

    @Test
    void doitPrevoirAPartirDeLaDateDemandeeLaProchaineOccurrenceDuJour() {
        // Arrange
        composer(List.of(pate, tarte));

        // Act
        Optional<PopularitesCycleVue> vue = grille(TOUT_LE_TENANT).traiter(new PopularitesCycleRequete(locataire, cycle.id(),
                Optional.of(LocalDate.parse("2026-11-05"))));

        // Assert
        assertThat(vue.orElseThrow().repas()).singleElement()
                .satisfies(repas -> assertThat(repas.popularite().dateReference()).isEqualTo(LocalDate.parse("2026-11-09")));
        assertThat(prevues.demandes()).singleElement().satisfies(demande -> assertThat(demande.typesPlat())
                .containsExactlyInAnyOrder(new TypePlatId(plat), new TypePlatId(dessert)));
    }

    @Test
    void doitNeRienDemanderPourUnRepasSansMetsTypeNiPourUnCycleVide() {
        // Arrange
        cycles.ajouter(cycle);
        Optional<PopularitesCycleVue> vide = grille(TOUT_LE_TENANT).traiter(new PopularitesCycleRequete(locataire, cycle.id(),
                Optional.empty()));
        composer(List.of(pain));

        // Act
        Optional<PopularitesCycleVue> sansType = grille(TOUT_LE_TENANT).traiter(new PopularitesCycleRequete(locataire, cycle.id(),
                Optional.empty()));

        // Assert
        assertThat(vide.orElseThrow().repas()).isEmpty();
        assertThat(sansType.orElseThrow().repas()).isEmpty();
        assertThat(prevues.demandes()).isEmpty();
    }

    @Test
    void doitTaireLaPopulariteDUnCycleHorsPortee() {
        // Arrange
        composer(List.of(pate, tarte));

        // Act
        Optional<PopularitesCycleVue> vue = grille(HORS_PORTEE).traiter(new PopularitesCycleRequete(locataire, cycle.id(),
                Optional.empty()));

        // Assert
        assertThat(vue).isEmpty();
        assertThat(prevues.lectures()).isZero();
    }

    @Test
    void doitSignalerAuControleLeMetsSousLaPopulariteMinimale() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "popularite-minimale", new ParametresRegle(Set.of(), List.of(),
                Optional.of(25), Set.of(new TypeRepasId(diner)), Set.of()), Severite.AVERTISSEMENT));
        composer(List.of(pate, tarte));

        // Act
        Optional<RapportControleVue> rapport = controle().traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        ResultatRegle resultat = rapport.orElseThrow().rapport().resultats().getFirst();
        assertThat(resultat.violations()).extracting(Violation::mets).containsExactly(List.of(tarte));
        assertThat(prevues.lectures()).isEqualTo(1);
    }

    @Test
    void doitNePasConsulterLaPrevisionSiAucuneRegleNeLitLaPopularite() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "non-redondance", CompositionFabrique.familles(Set.of(
                new FamilleId(UUID.randomUUID()))), Severite.BLOQUANTE));
        composer(List.of(pate, tarte));

        // Act
        Optional<RapportControleVue> rapport = controle().traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(rapport.orElseThrow().rapport().estBloquant()).isFalse();
        assertThat(prevues.lectures()).isZero();
    }

    @Test
    void doitRendreUnRapportConformePourUnCycleVideSansConsulterLaPrevision() {
        // Arrange
        regles.ajouter(ApplicationComposition.regle(locataire, "popularite-minimale", new ParametresRegle(Set.of(), List.of(),
                Optional.of(25), Set.of(), Set.of()), Severite.BLOQUANTE));
        cycles.ajouter(cycle);

        // Act
        Optional<RapportControleVue> rapport = controle().traiter(new ControlerCycleRequete(locataire, cycle.id(), Optional.empty()));

        // Assert
        assertThat(rapport.orElseThrow().rapport().estBloquant()).isFalse();
        assertThat(prevues.lectures()).isZero();
    }

    /** Compose le dîner du jour 1 sur la version courante (ajoute le cycle à la première composition). */
    private void composer(List<RecetteId> choix) {
        if (cycles.charger(locataire, cycle.id()).isEmpty()) {
            cycles.ajouter(cycle);
        }
        long version = cycles.charger(locataire, cycle.id()).orElseThrow().revision().version().numero();
        ComposerRepasGestionnaire composition = new ComposerRepasGestionnaire(new AccesCycle(cycles, TOUT_LE_TENANT),
                new RepasValidation(bottin, bottin, new VariantesValidation(bottin)), horloge);
        composition.traiter(new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(1, diner,
                choix.stream().map(RecetteId::valeur).toList()), Optional.empty(), new VersionAgregat(version), CompositionFabrique.CHEF));
    }
}
