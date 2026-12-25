package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Lignee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat de la composition des cycles (VF-08) : repas, état et validation enregistrés sur la version lue, et historique des
 * remplacements ; exécuté contre la doublure et contre PostgreSQL (LSP).
 */
public interface CompositionCyclesContrat {

    CycleMenusRepository cycles();

    HistoriqueMenusLecture historique();

    @Test
    default void doitEnregistrerLesRepasEtTracerChaqueRemplacementDuPlusRecentAuPlusAncien() {
        // Arrange
        Composition composition = composition(this);
        RecetteId pate = CompositionFabrique.recette();
        RecetteId soupe = CompositionFabrique.recette();
        composition.composer(List.of(pate, soupe), Optional.of(new Motif("Livraison manquée")), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        composition.composer(List.of(soupe), Optional.empty(), new Modification(new VersionAgregat(1), CompositionFabrique.CONTRATS,
                CompositionFabrique.MAINTENANT.plusSeconds(3_600)));

        // Act
        Page<ModificationMenuVue> page = historique().modifications(composition.locataire(), composition.id(), new Pagination(1, 10));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(ModificationMenuVue::choix, ModificationMenuVue::motif, ModificationMenuVue::auteur)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(new ModificationMenuVue.Choix(List.of(pate.valeur(), soupe.valeur()),
                                List.of(soupe.valeur())), Optional.empty(), CompositionFabrique.CONTRATS.sujet()),
                        org.assertj.core.groups.Tuple.tuple(new ModificationMenuVue.Choix(List.of(), List.of(pate.valeur(), soupe.valeur())),
                                Optional.of("Livraison manquée"), CompositionFabrique.CHEF.sujet()));
        assertThat(cycles().charger(composition.locataire(), composition.id()).orElseThrow().repas())
                .isEqualTo(Map.of(Composition.DINER_JOUR_1, List.of(soupe)));
    }

    @Test
    default void doitEffacerUnRepasComposeSansChoix() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        composition.composer(List.of(), Optional.empty(), CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Act
        Optional<CycleMenus> relu = cycles().charger(composition.locataire(), composition.id());

        // Assert
        assertThat(relu).get().satisfies(cycle -> assertThat(cycle.repas()).isEmpty())
                .extracting(cycle -> cycle.revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    default void doitEnregistrerLaSoumissionPuisLeRetourEtSonCommentaire() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        CycleMenus soumis = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        soumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        cycles().enregistrer(soumis, new VersionAgregat(1));
        CycleMenus retourne = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        retourne.retourner(new Commentaire("Trop de porc"), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        cycles().enregistrer(retourne, new VersionAgregat(2));

        // Act
        Optional<CycleMenus> relu = cycles().charger(composition.locataire(), composition.id());

        // Assert
        assertThat(relu).get().satisfies(cycle -> assertThat(cycle.etat()).isEqualTo(EtatCycle.RETOURNE))
                .extracting(CycleMenus::validation).isEqualTo(new Validation(
                        Optional.of(new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT)),
                        Optional.of(new Acte(CompositionFabrique.CONTRATS, CompositionFabrique.MAINTENANT)),
                        Optional.of(new Commentaire("Trop de porc"))));
    }

    @Test
    default void doitEnregistrerLApprobation() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        CycleMenus soumis = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        soumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        cycles().enregistrer(soumis, new VersionAgregat(1));
        CycleMenus approuve = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        approuve.approuver(CompositionFabrique.sansRegle(), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        cycles().enregistrer(approuve, new VersionAgregat(2));

        // Act
        Optional<CycleMenus> relu = cycles().charger(composition.locataire(), composition.id());

        // Assert
        assertThat(relu).get().satisfies(cycle -> assertThat(cycle.validation().commentaire()).isEmpty())
                .extracting(CycleMenus::etat).isEqualTo(EtatCycle.APPROUVE);
    }

    @Test
    default void doitRefuserUnEnregistrementSurUneVersionDepassee() {
        // Arrange
        Composition composition = composition(this);
        CycleMenus premier = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        CycleMenus second = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        premier.composer(Composition.DINER_JOUR_1, new ChoixRepas(List.of(CompositionFabrique.recette())), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        cycles().enregistrer(premier, VersionAgregat.INITIALE);
        second.composer(Composition.DINER_JOUR_1, new ChoixRepas(List.of(CompositionFabrique.recette())), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CONTRATS));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> cycles().enregistrer(second, VersionAgregat.INITIALE));
    }

    @Test
    default void doitNeRienLireDeLHistoriqueDepuisUnAutreTenant() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        Page<ModificationMenuVue> page = historique().modifications(new LocataireId(UUID.randomUUID()), composition.id(), new Pagination(1, 10));

        // Assert
        assertThat(page.elements()).isEmpty();
    }

    @Test
    default void doitRelireLesVariantesServiesEtLesTracerAvantEtApres() {
        // Arrange
        Composition composition = composition(this);
        RecetteId saute = CompositionFabrique.recette();
        RecetteId soupe = CompositionFabrique.recette();
        UUID lait = UUID.randomUUID();
        UUID farine = UUID.randomUUID();
        VariantesRepas variantes = new VariantesRepas(Map.of(saute, new VarianteServie(new TreeMap<>(Map.of(1, lait, 3, farine))),
                soupe, new VarianteServie(new TreeMap<>(Map.of(2, lait)))));
        composition.composer(new CycleMenus.Composition(new ChoixRepas(List.of(saute, soupe)), variantes),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        composition.composer(new CycleMenus.Composition(new ChoixRepas(List.of(saute)), VariantesRepas.AUCUNE),
                new Modification(new VersionAgregat(1), CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT.plusSeconds(60)));

        // Act
        Page<ModificationMenuVue> page = historique().modifications(composition.locataire(), composition.id(), new Pagination(1, 10));

        // Assert
        assertThat(page.elements().getFirst().choix().variantesAvant()).isEqualTo(Map.of(saute.valeur(), Map.of(1, lait, 3, farine),
                soupe.valeur(), Map.of(2, lait)));
        assertThat(page.elements().getFirst().choix().variantesApres()).isEmpty();
        assertThat(page.elements().getLast().choix().variantesAvant()).isEmpty();
        assertThat(cycles().charger(composition.locataire(), composition.id())).get()
                .extracting(relu -> relu.variantes(Composition.DINER_JOUR_1)).isEqualTo(VariantesRepas.AUCUNE);
    }

    @Test
    default void doitRelireLaVarianteServieDUnRepas() {
        // Arrange
        Composition composition = composition(this);
        RecetteId saute = CompositionFabrique.recette();
        VariantesRepas variantes = new VariantesRepas(Map.of(saute, new VarianteServie(new TreeMap<>(Map.of(1, UUID.randomUUID())))));
        composition.composer(new CycleMenus.Composition(new ChoixRepas(List.of(CompositionFabrique.recette(), saute)), variantes),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        CycleMenus relu = cycles().charger(composition.locataire(), composition.id()).orElseThrow();

        // Assert
        assertThat(relu.variantes(Composition.DINER_JOUR_1)).isEqualTo(variantes);
        assertThat(relu.menus().variantes()).containsOnlyKeys(Composition.DINER_JOUR_1);
    }

    @Test
    default void doitRelireUneNouvelleVersionEtSaLignee() {
        // Arrange
        CycleMenus approuve = approuve(this);
        Acte creation = new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT.plusSeconds(60));
        CycleMenus nouvelle = approuve.nouvelleVersion(new CycleId(UUID.randomUUID()), creation);
        cycles().ajouter(nouvelle);

        // Act
        CycleMenus relue = cycles().charger(nouvelle.locataire(), nouvelle.id()).orElseThrow();

        // Assert
        assertThat(List.of(relue.etat(), relue.lignee(), relue.repas(), relue.revision().version()))
                .containsExactly(EtatCycle.BROUILLON, new Lignee(2, Optional.of(new Lignee.Derivation(approuve.id(), creation))),
                        approuve.repas(), VersionAgregat.INITIALE);
    }

    @Test
    default void doitRefuserUneSecondeNouvelleVersionDuMemeCycle() {
        // Arrange
        CycleMenus approuve = approuve(this);
        Acte creation = new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT);
        cycles().ajouter(approuve.nouvelleVersion(new CycleId(UUID.randomUUID()), creation));
        CycleMenus seconde = approuve.nouvelleVersion(new CycleId(UUID.randomUUID()), creation);

        // Act & Assert
        assertThatExceptionOfType(NouvelleVersionExistante.class).isThrownBy(() -> cycles().ajouter(seconde));
    }

    @Test
    default void doitEnregistrerLeRemplacementDUnCycleApprouve() {
        // Arrange
        CycleMenus approuve = approuve(this);
        approuve.remplacer(CompositionFabrique.modification(3, CompositionFabrique.CONTRATS));
        cycles().enregistrer(approuve, new VersionAgregat(3));

        // Act
        CycleMenus relu = cycles().charger(approuve.locataire(), approuve.id()).orElseThrow();

        // Assert
        assertThat(List.of(relu.etat(), relu.revision().version())).containsExactly(EtatCycle.REMPLACE, new VersionAgregat(4));
    }

    @Test
    default void doitRelireLesReglesFigeesALApprobation() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        CycleMenus soumis = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        soumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        cycles().enregistrer(soumis, new VersionAgregat(1));
        RegleAppliquee regle = new RegleAppliquee(new RegleId(UUID.randomUUID()), new CodeStrategie("repetition"),
                CompositionFabrique.seuil(Optional.of(7)), Severite.AVERTISSEMENT, Optional.of(new TypeSiteId(UUID.randomUUID())));
        ReglesFigees figees = new ReglesFigees(CompositionFabrique.MAINTENANT, List.of(new RegleFigee(regle, 4)));
        CycleMenus approuve = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        approuve.approuver(figees, CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        cycles().enregistrer(approuve, new VersionAgregat(2));

        // Act
        CycleMenus relu = cycles().charger(composition.locataire(), composition.id()).orElseThrow();

        // Assert
        assertThat(relu.validation().reglesFigees()).contains(figees);
    }

    @Test
    default void doitEnregistrerLesCommentairesParCelluleDuRetourPuisLesEffacerALaSoumission() {
        // Arrange
        Composition composition = composition(this);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        CycleMenus soumis = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        soumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        cycles().enregistrer(soumis, new VersionAgregat(1));
        CycleMenus retourne = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        Map<RepasDuCycle, Commentaire> cellules = Map.of(Composition.DINER_JOUR_1, new Commentaire("Trop de friture"));
        retourne.retourner(new Retour(Optional.empty(), cellules), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        cycles().enregistrer(retourne, new VersionAgregat(2));
        Map<RepasDuCycle, Commentaire> relus = cycles().charger(composition.locataire(), composition.id()).orElseThrow().validation().cellules();
        CycleMenus resoumis = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        resoumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(3, CompositionFabrique.CHEF));
        cycles().enregistrer(resoumis, new VersionAgregat(3));

        // Act
        CycleMenus relu = cycles().charger(composition.locataire(), composition.id()).orElseThrow();

        // Assert
        assertThat(List.of(relus, relu.validation().cellules())).containsExactly(cellules, Map.of());
    }

    @Test
    default void doitRelireLesMetsRecommandesEtTracerCeuxQuiSontEcartes() {
        // Arrange
        Composition composition = composition(this);
        RecetteId poulet = CompositionFabrique.recette();
        RecetteId tofu = CompositionFabrique.recette();
        CycleMenus lu = cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        lu.accepter(Composition.DINER_JOUR_1, new ChoixRepas(List.of(poulet)), CycleMenus.Remplacement.recommandation(poulet, Optional.empty()),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        cycles().enregistrer(lu, VersionAgregat.INITIALE);
        Set<RecetteId> recommandes = cycles().charger(composition.locataire(), composition.id()).orElseThrow()
                .recommandes(Composition.DINER_JOUR_1);
        composition.composer(List.of(tofu), Optional.of(new Motif("Arrivage de tofu")), CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Act
        Page<ModificationMenuVue> page = historique().modifications(composition.locataire(), composition.id(), new Pagination(1, 10));

        // Assert
        assertThat(recommandes).containsExactly(poulet);
        assertThat(page.elements()).extracting(vue -> Map.entry(vue.choix().apres(), vue.choix().recommandesEcartes()))
                .containsExactlyInAnyOrder(Map.entry(List.of(tofu.valeur()), Set.of(poulet.valeur())),
                        Map.entry(List.of(poulet.valeur()), Set.<UUID>of()));
    }

    /** Cycle approuvé et enregistré, à la version 3, dont le dîner du jour 1 est composé. */
    private static CycleMenus approuve(CompositionCyclesContrat contrat) {
        Composition composition = composition(contrat);
        composition.composer(List.of(CompositionFabrique.recette()), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        CycleMenus soumis = contrat.cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        soumis.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        contrat.cycles().enregistrer(soumis, new VersionAgregat(1));
        CycleMenus approuve = contrat.cycles().charger(composition.locataire(), composition.id()).orElseThrow();
        approuve.approuver(CompositionFabrique.sansRegle(), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        contrat.cycles().enregistrer(approuve, new VersionAgregat(2));
        return contrat.cycles().charger(composition.locataire(), composition.id()).orElseThrow();
    }

    private static Composition composition(CompositionCyclesContrat contrat) {
        CycleMenus cycle = MenuFabrique.brouillon(new LocataireId(UUID.randomUUID()), MenuFabrique.site(), 7, "2026-11-02");
        contrat.cycles().ajouter(cycle);
        return new Composition(contrat.cycles(), cycle);
    }

    /** Cycle en brouillon enregistré, dont on compose le dîner du jour 1 en relisant chaque fois la version courante. */
    record Composition(CycleMenusRepository cycles, CycleMenus cycle) {

        static final RepasDuCycle DINER_JOUR_1 = new RepasDuCycle(1, CompositionFabrique.typeRepas());

        LocataireId locataire() {
            return cycle.locataire();
        }

        ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId id() {
            return cycle.id();
        }

        void composer(List<RecetteId> choix, Optional<Motif> motif, Modification modification) {
            CycleMenus lu = cycles.charger(locataire(), id()).orElseThrow();
            lu.composer(DINER_JOUR_1, new ChoixRepas(choix), motif, modification);
            cycles.enregistrer(lu, modification.versionLue());
        }

        void composer(CycleMenus.Composition choix, Modification modification) {
            CycleMenus lu = cycles.charger(locataire(), id()).orElseThrow();
            lu.composer(DINER_JOUR_1, choix, Optional.empty(), modification);
            cycles.enregistrer(lu, modification.versionLue());
        }
    }
}
