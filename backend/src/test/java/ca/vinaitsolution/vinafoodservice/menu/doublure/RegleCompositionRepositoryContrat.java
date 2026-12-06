package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des règles de composition (écriture et lecture), exécuté contre la doublure et contre PostgreSQL (LSP, ADR 0119). */
public interface RegleCompositionRepositoryContrat {

    RegleCompositionRepository regles();

    ReglesLecture lecture();

    @Test
    default void doitRelireUneRegleEtTousSesParametresDansSonTenant() {
        // Arrange
        ParametresRegle parametres = new ParametresRegle(Set.of(CompositionFabrique.famille(), CompositionFabrique.famille()),
                List.of(new Accord(CompositionFabrique.famille(), CompositionFabrique.famille()),
                        new Accord(CompositionFabrique.famille(), CompositionFabrique.famille())),
                Optional.of(3), Set.of(CompositionFabrique.typeRepas()), Set.of(CompositionFabrique.typePlat()));
        RegleComposition regle = regle(new LocataireId(UUID.randomUUID()), "harmonie", parametres, true);
        regles().ajouter(regle);

        // Act
        Optional<RegleComposition> relue = regles().charger(regle.locataire(), regle.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(regle);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        RegleComposition regle = regle(new LocataireId(UUID.randomUUID()), "repetition", CompositionFabrique.seuil(Optional.of(3)), true);
        regles().ajouter(regle);

        // Act
        Optional<RegleComposition> relue = regles().charger(new LocataireId(UUID.randomUUID()), regle.id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitEnregistrerUneModificationSurLaVersionLue() {
        // Arrange
        RegleComposition regle = regle(new LocataireId(UUID.randomUUID()), "repetition", CompositionFabrique.seuil(Optional.of(3)), true);
        regles().ajouter(regle);
        RegleComposition modifiee = regle.modifier(new RegleComposition.Definition(new CodeStrategie("repetition"),
                CompositionFabrique.seuil(Optional.empty()), Severite.BLOQUANTE, false), CompositionFabrique.modification(0, CompositionFabrique.CONTRATS));
        regles().enregistrer(modifiee, VersionAgregat.INITIALE);

        // Act
        Optional<RegleComposition> relue = regles().charger(regle.locataire(), regle.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(modifiee);
    }

    @Test
    default void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        RegleComposition regle = regle(new LocataireId(UUID.randomUUID()), "repetition", CompositionFabrique.seuil(Optional.of(3)), true);
        regles().ajouter(regle);
        RegleComposition.Definition definition = regle.definition();
        regles().enregistrer(regle.modifier(definition, CompositionFabrique.modification(0, CompositionFabrique.CONTRATS)), VersionAgregat.INITIALE);
        RegleComposition perimee = regle.modifier(definition, CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> regles().enregistrer(perimee, VersionAgregat.INITIALE));
    }

    @Test
    default void doitCompterLesReglesEtNeRendreQueLesActives() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleComposition active = regle(locataire, "repetition", CompositionFabrique.seuil(Optional.of(3)), true);
        regles().ajouter(active);
        regles().ajouter(regle(locataire, "non-redondance", CompositionFabrique.familles(Set.of(CompositionFabrique.famille())), false));
        regles().ajouter(regle(new LocataireId(UUID.randomUUID()), "repetition", CompositionFabrique.seuil(Optional.of(3)), true));

        // Act
        List<RegleAppliquee> actives = lecture().actives(locataire);

        // Assert
        assertThat(actives).containsExactly(active.appliquee());
    }

    @Test
    default void doitRefuserLaRegleQuiDepasseLePlafondDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        IntStream.range(0, RegleComposition.PLAFOND).forEach(rang -> regles().ajouter(regle(locataire, "repetition",
                CompositionFabrique.seuil(Optional.of(3)), false)));
        RegleComposition derniere = regle(locataire, "repetition", CompositionFabrique.seuil(Optional.of(3)), true);

        // Act & Assert
        assertThatExceptionOfType(PlafondReglesAtteint.class).isThrownBy(() -> regles().ajouter(derniere));
    }

    @Test
    default void doitCompterLePlafondParTenant() {
        // Arrange
        LocataireId plein = new LocataireId(UUID.randomUUID());
        IntStream.range(0, RegleComposition.PLAFOND).forEach(rang -> regles().ajouter(regle(plein, "repetition",
                CompositionFabrique.seuil(Optional.of(3)), false)));
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        regles().ajouter(regle(voisin, "repetition", CompositionFabrique.seuil(Optional.of(3)), true));

        // Assert
        assertThat(List.of(lecture().regles(plein).size(), lecture().regles(voisin).size())).containsExactly(RegleComposition.PLAFOND, 1);
    }

    @Test
    default void doitListerLesReglesParStrategie() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regles().ajouter(regle(locataire, "repetition", CompositionFabrique.seuil(Optional.of(3)), true));
        regles().ajouter(regle(locataire, "harmonie", CompositionFabrique.accords(List.of(new Accord(CompositionFabrique.famille(),
                CompositionFabrique.famille()))), false));

        // Act
        List<RegleVue> lues = lecture().regles(locataire);

        // Assert
        assertThat(lues).extracting(RegleVue::strategie, RegleVue::estActive, RegleVue::version)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("harmonie", false, 0L),
                        org.assertj.core.groups.Tuple.tuple("repetition", true, 0L));
    }

    private static RegleComposition regle(LocataireId locataire, String strategie, ParametresRegle parametres, boolean estActive) {
        return RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire,
                new RegleComposition.Definition(new CodeStrategie(strategie), parametres, Severite.AVERTISSEMENT, estActive),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
    }
}
