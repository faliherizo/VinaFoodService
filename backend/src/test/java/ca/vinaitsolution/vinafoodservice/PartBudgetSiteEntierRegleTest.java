package ca.vinaitsolution.vinafoodservice;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/** La règle {@code siteEntierCreeParDesClassesNommees} attrape une classe hors de sa liste (ADR 0195). */
@Tag("architecture")
class PartBudgetSiteEntierRegleTest {

    /** Hors liste : crée le site entier par un appel, puis par une référence de constructeur. */
    static final class Usurpatrice {

        PartBudget parAppel() {
            return new PartBudget.SiteEntier();
        }

        Supplier<PartBudget> parReference() {
            return PartBudget.SiteEntier::new;
        }
    }

    @Test
    void doitSignalerChaqueCreationDuSiteEntierHorsDeLaListe() {
        // Arrange
        JavaClasses classes = new ClassFileImporter().importClasses(Usurpatrice.class, PermissionsEffectivesVue.class);

        // Act
        EvaluationResult resultat = ArchitectureTest.siteEntierCreeParDesClassesNommees.evaluate(classes);

        // Assert
        assertThat(resultat.getFailureReport().getDetails()).hasSize(2)
                .allSatisfy(detail -> assertThat(detail).contains(Usurpatrice.class.getName()));
    }
}
