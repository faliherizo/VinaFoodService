package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonConforme;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleVide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Composition, soumission et validation d'un cycle ; règles et classements des mets (VF-08, ADR 0119 et 0120). */
class CycleMenusCompositionTest {

    private static final RapportControle CONFORME = new RapportControle(List.of());

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final RecetteId soupe = CompositionFabrique.recette();
    private final RecetteId poulet = CompositionFabrique.recette();

    @Test
    void doitComposerUnRepasEtTracerLeRemplacement() {
        // Arrange
        CycleMenus cycle = brouillon();

        // Act
        ModificationMenu trace = cycle.composer(new RepasDuCycle(1, diner), new ChoixRepas(List.of(soupe, poulet)),
                Optional.of(new Motif("Arrivage de poulet")), CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.repas()).containsExactly(Map.entry(new RepasDuCycle(1, diner), List.of(soupe, poulet)));
        assertThat(cycle.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(cycle.modifications()).containsExactly(trace);
        assertThat(trace.changement()).isEqualTo(new ModificationMenu.Changement(List.of(), List.of(soupe, poulet)));
    }

    @Test
    void doitRemplacerLesChoixPrecedentsDuRepas() {
        // Arrange
        CycleMenus cycle = composeAuJour(1, List.of(soupe, poulet));

        // Act
        ModificationMenu trace = cycle.composer(new RepasDuCycle(1, diner), new ChoixRepas(List.of(poulet)), Optional.empty(),
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(trace.changement()).isEqualTo(new ModificationMenu.Changement(List.of(soupe, poulet), List.of(poulet)));
        assertThat(cycle.menus().choix(new RepasDuCycle(1, diner))).containsExactly(poulet);
    }

    @Test
    void doitEffacerLeRepasSurUnChoixVide() {
        // Arrange
        CycleMenus cycle = composeAuJour(2, List.of(soupe));

        // Act
        cycle.composer(new RepasDuCycle(2, diner), new ChoixRepas(List.of()), Optional.empty(),
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.repas()).isEmpty();
    }

    @Test
    void doitRefuserDeComposerSurUneVersionDepassee() {
        // Arrange
        CycleMenus cycle = composeAuJour(1, List.of(soupe));
        ChoixRepas choix = new ChoixRepas(List.of(poulet));
        Modification perimee = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> cycle.composer(new RepasDuCycle(1, diner), choix, Optional.empty(), perimee));
    }

    @Test
    void doitRefuserUnRepasHorsDuCycle() {
        // Arrange
        CycleMenus cycle = brouillon();
        ChoixRepas choix = new ChoixRepas(List.of(soupe));
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> cycle.composer(new RepasDuCycle(15, diner), choix, Optional.empty(), modification))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", "menu.exception.jour-hors-cycle"));
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = {"EN_VALIDATION", "APPROUVE"})
    void doitRefuserDeComposerUnCycleEnValidationOuApprouve(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of());
        ChoixRepas choix = new ChoixRepas(List.of(soupe));
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleNonModifiable.class)
                .isThrownBy(() -> cycle.composer(new RepasDuCycle(1, diner), choix, Optional.empty(), modification));
    }

    @Test
    void doitRefuserUnCycleDePlusDeCinqCentsMetsDistincts() {
        // Arrange
        Map<RepasDuCycle, List<RecetteId>> repas = new HashMap<>();
        TypeRepasId dejeuner = CompositionFabrique.typeRepas();
        IntStream.rangeClosed(1, 125).forEach(jour -> repas.put(new RepasDuCycle((jour - 1) % 120 + 1, jour > 120 ? dejeuner : diner),
                IntStream.range(0, 4).mapToObj(rang -> CompositionFabrique.recette()).toList()));
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(MenuFabrique.site(),
                120, "2026-11-02"), new CycleMenus.Contenu(EtatCycle.BROUILLON, Map.of(), repas, CycleMenus.Suivi.INITIAL));
        ChoixRepas unDeTrop = new ChoixRepas(List.of(CompositionFabrique.recette()));
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CHEF);
        TypeRepasId souper = CompositionFabrique.typeRepas();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> cycle.composer(new RepasDuCycle(1, souper), unDeTrop, Optional.empty(), modification))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("choix", "menu.cycle.mets-trop-nombreux"));
    }

    @Test
    void doitSoumettreUnCycleComposeEtConforme() {
        // Arrange
        CycleMenus cycle = composeAuJour(1, List.of(soupe));

        // Act
        cycle.soumettre(CONFORME, CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.etat()).isEqualTo(EtatCycle.EN_VALIDATION);
        assertThat(cycle.validation()).isEqualTo(Validation.soumise(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
        assertThat(cycle.revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    void doitRefuserDeSoumettreUnCycleSansRepas() {
        // Arrange
        CycleMenus cycle = brouillon();
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleVide.class).isThrownBy(() -> cycle.soumettre(CONFORME, modification));
    }

    @Test
    void doitRefuserDeSoumettreUnCycleQuiVioleUneRegleBloquante() {
        // Arrange
        CycleMenus cycle = composeAuJour(1, List.of(soupe));
        RegleAppliquee regle = CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of()), Severite.BLOQUANTE);
        RapportControle bloquant = new RapportControle(List.of(ResultatRegle.evaluee(regle,
                List.of(new Violation(new RepasDuCycle(1, diner), List.of(soupe), List.of(new Facteur("famille", "f")))), List.of())));
        Modification modification = CompositionFabrique.modification(1, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleNonConforme.class).isThrownBy(() -> cycle.soumettre(bloquant, modification));
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = {"EN_VALIDATION", "APPROUVE"})
    void doitRefuserDeSoumettreUnCycleDejaSoumisOuApprouve(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of());
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> cycle.soumettre(CONFORME, modification));
    }

    @Test
    void doitRefuserDeSoumettreSurUneVersionDepassee() {
        // Arrange
        CycleMenus cycle = composeAuJour(1, List.of(soupe));
        Modification perimee = CompositionFabrique.modification(0, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> cycle.soumettre(CONFORME, perimee));
    }

    @Test
    void doitApprouverUnCycleSoumisParUneAutrePersonne() {
        // Arrange
        CycleMenus cycle = soumis();

        // Act
        cycle.approuver(CompositionFabrique.sansRegle(), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(cycle.etat()).isEqualTo(EtatCycle.APPROUVE);
        assertThat(cycle.validation().decision()).contains(new Acte(CompositionFabrique.CONTRATS,
                CompositionFabrique.MAINTENANT));
        assertThat(cycle.validation().commentaire()).isEmpty();
    }

    @Test
    void doitRetournerUnCycleSoumisAvecUnCommentaire() {
        // Arrange
        CycleMenus cycle = soumis();

        // Act
        cycle.retourner(new Commentaire("Trop de friture"), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(cycle.etat()).isEqualTo(EtatCycle.RETOURNE);
        assertThat(cycle.validation().commentaire()).contains(new Commentaire("Trop de friture"));
        assertThat(cycle.etat().estModifiable()).isTrue();
    }

    @Test
    void doitResoumettreUnCycleRetourneApresCorrection() {
        // Arrange
        CycleMenus cycle = soumis();
        cycle.retourner(new Commentaire("Trop de friture"), CompositionFabrique.modification(2, CompositionFabrique.CONTRATS));
        cycle.composer(new RepasDuCycle(1, diner), new ChoixRepas(List.of(poulet)), Optional.empty(),
                CompositionFabrique.modification(3, CompositionFabrique.CHEF));

        // Act
        cycle.soumettre(CONFORME, CompositionFabrique.modification(4, CompositionFabrique.CHEF));

        // Assert
        assertThat(cycle.etat()).isEqualTo(EtatCycle.EN_VALIDATION);
        assertThat(cycle.validation().decision()).isEmpty();
    }

    @Test
    void doitRefuserQueLAuteurDeLaSoumissionLApprouve() {
        // Arrange
        CycleMenus cycle = soumis();
        Modification parLAuteur = CompositionFabrique.modification(2, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationParLAuteur.class).isThrownBy(() -> cycle.approuver(CompositionFabrique.sansRegle(), parLAuteur));
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = {"BROUILLON", "APPROUVE", "RETOURNE"})
    void doitRefuserDeDeciderUnCycleQuiNEstPasEnValidation(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of());
        Commentaire commentaire = new Commentaire("Non");
        Modification modification = CompositionFabrique.modification(0, CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> cycle.retourner(commentaire, modification));
    }

    @Test
    void doitDonnerSesMenusAuxReglesEtAuCout() {
        // Arrange
        CycleMenus cycle = composeAuJour(3, List.of(soupe));
        cycle.prevoirException(5, MenuFabrique.journee());

        // Act
        var menus = cycle.menus();

        // Assert
        assertThat(menus.duree()).isEqualTo(cycle.planification().duree());
        assertThat(menus.joursException()).containsExactly(5);
        assertThat(menus.choix(new RepasDuCycle(3, diner))).containsExactly(soupe);
        assertThat(cycle.site()).isEqualTo(cycle.planification().site());
    }

    @Test
    void doitCreerUneRegleALaVersionZero() {
        // Arrange
        RegleComposition.Definition definition = definition(Severite.AVERTISSEMENT);

        // Act
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire, definition,
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));

        // Assert
        assertThat(regle.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(regle.revision().auteur()).contains(CompositionFabrique.CHEF);
        assertThat(regle.appliquee()).isEqualTo(new RegleAppliquee(regle.id(), definition.strategie(), definition.parametres(),
                Severite.AVERTISSEMENT));
    }

    @Test
    void doitModifierUneRegleSurLaVersionLue() {
        // Arrange
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire, definition(Severite.AVERTISSEMENT),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));

        // Act
        RegleComposition modifiee = regle.modifier(definition(Severite.BLOQUANTE),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Assert
        assertThat(modifiee.definition().severite()).isEqualTo(Severite.BLOQUANTE);
        assertThat(modifiee.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserDeModifierUneRegleSurUneVersionDepassee() {
        // Arrange
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire, definition(Severite.AVERTISSEMENT),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
        RegleComposition.Definition nouvelle = definition(Severite.BLOQUANTE);
        Modification perimee = CompositionFabrique.modification(4, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> regle.modifier(nouvelle, perimee));
    }

    @Test
    void doitNaitreSansFamilleALaVersionZero() {
        // Act
        ClassementMets classement = ClassementMets.jamaisClasse(locataire, soupe);

        // Assert
        assertThat(classement.familles()).isEqualTo(FamillesDuMets.AUCUNE);
        assertThat(classement.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitClasserUnMetsSurLaVersionLue() {
        // Arrange
        ClassementMets classement = ClassementMets.jamaisClasse(locataire, poulet);
        FamillesDuMets volaille = new FamillesDuMets(Set.of(CompositionFabrique.famille()));

        // Act
        ClassementMets classe = classement.remplacer(volaille, CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Assert
        assertThat(classe.familles()).isEqualTo(volaille);
        assertThat(classe.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 7})
    void doitRefuserDeClasserSurUneVersionDepassee(long versionLue) {
        // Arrange
        ClassementMets classement = ClassementMets.jamaisClasse(locataire, poulet);
        Modification perimee = CompositionFabrique.modification(versionLue, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> classement.remplacer(FamillesDuMets.AUCUNE, perimee));
    }

    private CycleMenus brouillon() {
        return MenuFabrique.brouillon(locataire, MenuFabrique.site(), 14, "2026-11-02");
    }

    /** Brouillon à la version 1, dont le dîner de ce jour a ces choix. */
    private CycleMenus composeAuJour(int jour, List<RecetteId> choix) {
        CycleMenus cycle = brouillon();
        cycle.composer(new RepasDuCycle(jour, diner), new ChoixRepas(choix), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        return cycle;
    }

    /** Cycle soumis par le chef, à la version 2. */
    private CycleMenus soumis() {
        CycleMenus cycle = composeAuJour(1, List.of(soupe));
        cycle.soumettre(CONFORME, CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        return cycle;
    }

    private static RegleComposition.Definition definition(Severite severite) {
        return new RegleComposition.Definition(new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(7)), severite,
                true);
    }
}
