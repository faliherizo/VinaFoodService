package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Codes de modules, état d'un tenant et règles d'activation : socle, modules inconnus, dépendances (MT-10 a, règle 2). */
class ModulesDomaineTest {

    private static final CodeModule SURVEILLANCE = new CodeModule("surveillance");
    private static final CodeModule ALERTE = new CodeModule("alerte");
    private static final CodeModule IDENTITE = new CodeModule("identite");
    private static final PolitiqueActivationModules POLITIQUE = new PolitiqueActivationModules(Set.of(SURVEILLANCE, ALERTE, IDENTITE),
            Set.of(IDENTITE), Map.of(ALERTE, Set.of(SURVEILLANCE)));

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Alerte", "a", "alerte-2", ""})
    void doitRefuserUnCodeMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeModule(code)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("inactifs", "locataire.module-inconnu")));
    }

    @Test
    void doitOrdonnerLesCodesEtDireUnModuleActifTantQuIlNEstPasDesactive() {
        // Act
        ModulesLocataire modules = new ModulesLocataire(new LocataireId(UUID.randomUUID()), Set.of(ALERTE));

        // Assert
        assertThat(modules.estActif(ALERTE)).isFalse();
        assertThat(modules.estActif(SURVEILLANCE)).isTrue();
        assertThat(ALERTE.compareTo(SURVEILLANCE)).isNegative();
    }

    @Test
    void doitAccepterLaDesactivationDUnModuleEtDeCeuxQuiEnDependent() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> POLITIQUE.verifier(Set.of(SURVEILLANCE, ALERTE)));
    }

    @Test
    void doitRapporterEnUneFoisModuleInconnuSocleEtDependanceRequise() {
        // Arrange
        Set<CodeModule> inactifs = Set.of(new CodeModule("inconnu"), IDENTITE, SURVEILLANCE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> POLITIQUE.verifier(inactifs)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("inactifs", "locataire.module-inconnu"), new ErreurChamp("inactifs", "locataire.module-socle"),
                        new ErreurChamp("inactifs", "locataire.module-dependance")));
    }

    @Test
    void doitExposerLeSocleEtLesDependances() {
        // Act
        Set<CodeModule> dependances = POLITIQUE.dependancesDe(ALERTE);

        // Assert
        assertThat(dependances).containsExactly(SURVEILLANCE);
        assertThat(POLITIQUE.dependancesDe(SURVEILLANCE)).isEmpty();
        assertThat(POLITIQUE.estSocle(IDENTITE)).isTrue();
        assertThat(POLITIQUE.estSocle(ALERTE)).isFalse();
    }
}
