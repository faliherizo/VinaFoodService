package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Simultaneite;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écritures du module menu sur la version lue, sous concurrence (VF-69, ADR 0040) : la seconde attend la première, ne l'écrase pas, et
 * son refus nomme l'auteur de la première.
 */
class ConcurrenceMenuPostgresTest extends IntegrationPostgres {

    private static final RepasDuCycle DINER = new RepasDuCycle(1, CompositionFabrique.typeRepas());
    private static final String ACCEPTE = "accepté";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private ClassementMetsRepository classements;
    @Autowired
    private RegleCompositionRepository regles;
    @Autowired
    private CycleMenusRepository cycles;
    @Autowired
    private HistoriqueMenusLecture historique;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitGarderLePremierClassementEtNommerSonAuteurAuSecond() {
        // Arrange
        RecetteId mets = CompositionFabrique.recette();
        ClassementMets premier = classement(mets, CompositionFabrique.CHEF);
        ClassementMets second = classement(mets, CompositionFabrique.CONTRATS);

        // Act
        Simultaneite.Issues<String> issues = enMemeTemps(() -> classements.enregistrer(premier, VersionAgregat.INITIALE),
                () -> classements.enregistrer(second, VersionAgregat.INITIALE));

        // Assert
        assertThat(issues).isEqualTo(new Simultaneite.Issues<>(ACCEPTE, CompositionFabrique.CHEF.sujet()));
        assertThat(classements.charger(locataire, mets)).contains(premier);
    }

    @Test
    void doitGarderLaPremiereModificationDUneRegleEtNommerSonAuteurALaSeconde() {
        // Arrange
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire, new RegleComposition.Definition(
                new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(3)), Severite.AVERTISSEMENT, true),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
        regles.ajouter(regle);
        RegleComposition premiere = regle.modifier(regle.definition(), CompositionFabrique.modification(0, CompositionFabrique.CONTRATS));
        RegleComposition seconde = regle.modifier(regle.definition(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act
        Simultaneite.Issues<String> issues = enMemeTemps(() -> regles.enregistrer(premiere, VersionAgregat.INITIALE),
                () -> regles.enregistrer(seconde, VersionAgregat.INITIALE));

        // Assert
        assertThat(issues).isEqualTo(new Simultaneite.Issues<>(ACCEPTE, CompositionFabrique.CONTRATS.sujet()));
        assertThat(regles.charger(locataire, regle.id())).contains(premiere);
    }

    @Test
    void doitGarderLePremierMenuComposeSansHistoriqueDuSecond() {
        // Arrange
        CycleMenus cycle = cycle();
        List<RecetteId> retenus = List.of(CompositionFabrique.recette());
        CycleMenus premier = compose(cycle, retenus, CompositionFabrique.CHEF);
        CycleMenus second = compose(cycle, List.of(CompositionFabrique.recette()), CompositionFabrique.CONTRATS);

        // Act
        Simultaneite.Issues<String> issues = enMemeTemps(() -> cycles.enregistrer(premier, VersionAgregat.INITIALE),
                () -> cycles.enregistrer(second, VersionAgregat.INITIALE));

        // Assert
        assertThat(issues).isEqualTo(new Simultaneite.Issues<>(ACCEPTE, CompositionFabrique.CHEF.sujet()));
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().repas()).isEqualTo(Map.of(DINER, retenus));
        assertThat(historique.modifications(locataire, cycle.id(), new Pagination(1, 10)).elements())
                .extracting(ModificationMenuVue::auteur).containsExactly(CompositionFabrique.CHEF.sujet());
    }

    /** Lecture et écritures d'une même transaction : l'ordre des choix et chaque remplacement du même repas sont conservés. */
    @Test
    void doitRemplacerDeuxFoisLeMemeRepasDansUneTransaction() {
        // Arrange
        CycleMenus cycle = cycle();
        List<RecetteId> premiers = List.of(CompositionFabrique.recette(), CompositionFabrique.recette(), CompositionFabrique.recette());
        List<RecetteId> derniers = List.of(premiers.getLast(), premiers.getFirst());

        // Act
        Map<RepasDuCycle, List<RecetteId>> relus = transaction.execute(statut -> {
            cycles.enregistrer(compose(cycle, premiers, CompositionFabrique.CHEF), VersionAgregat.INITIALE);
            CycleMenus lu = cycles.charger(locataire, cycle.id()).orElseThrow();
            lu.composer(DINER, new ChoixRepas(derniers), Optional.empty(), CompositionFabrique.modification(1, CompositionFabrique.CHEF));
            lu.composer(DINER, new ChoixRepas(premiers), Optional.empty(), CompositionFabrique.modification(2, CompositionFabrique.CHEF));
            cycles.enregistrer(lu, new VersionAgregat(1));
            return cycles.charger(locataire, cycle.id()).orElseThrow().repas();
        });

        // Assert
        assertThat(relus).isEqualTo(Map.of(DINER, premiers));
        assertThat(historique.modifications(locataire, cycle.id(), new Pagination(1, 10)).total()).isEqualTo(3);
    }

    private Simultaneite.Issues<String> enMemeTemps(Runnable premiere, Runnable seconde) {
        return Simultaneite.jouer(transaction, issue(premiere), issue(seconde));
    }

    /** « accepté », ou le sujet que le refus désigne comme auteur de la version en vigueur. */
    private static Supplier<String> issue(Runnable ecriture) {
        return () -> {
            try {
                ecriture.run();
                return ACCEPTE;
            } catch (ModificationConcurrente refus) {
                return refus.sujetAuteur().orElseThrow();
            }
        };
    }

    private ClassementMets classement(RecetteId mets, Acteur auteur) {
        return ClassementMets.jamaisClasse(locataire, mets).remplacer(new FamillesDuMets(Set.of(CompositionFabrique.famille())),
                CompositionFabrique.modification(0, auteur));
    }

    private CycleMenus cycle() {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");
        cycles.ajouter(cycle);
        return cycle;
    }

    private CycleMenus compose(CycleMenus cycle, List<RecetteId> choix, Acteur auteur) {
        CycleMenus lu = cycles.charger(locataire, cycle.id()).orElseThrow();
        lu.composer(DINER, new ChoixRepas(choix), Optional.empty(), CompositionFabrique.modification(0, auteur));
        return lu;
    }
}
