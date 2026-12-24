package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePopularite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des paramètres du coût par convive (écriture et lecture, VF-89), exécuté contre la doublure et contre PostgreSQL (LSP) :
 * un tenant qui n'a rien fixé a les parts égales à la version 0 ; chaque écriture se fait sur la version lue.
 */
public interface ParametresCoutContrat {

    ParametresCoutRepository repository();

    ParametresCoutLecture lecture();

    @Test
    default void doitLireLesPartsEgalesALaVersionZeroPourUnTenantQuiNARienFixe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresCoutVue lus = lecture().parametres(locataire);
        Optional<ParametresCoutConvive> charges = repository().charger(locataire);

        // Assert
        assertThat(lus).isEqualTo(new ParametresCoutVue(PolitiqueCoutConvivePartsEgales.CODE, 0));
        assertThat(charges).isEmpty();
    }

    @Test
    default void doitRelireLaStrategieFixeeSurLaVersionZero() {
        // Arrange
        ParametresCoutConvive fixes = popularite(new LocataireId(UUID.randomUUID()));

        // Act
        repository().enregistrer(fixes, VersionAgregat.INITIALE);

        // Assert
        assertThat(repository().charger(fixes.locataire())).get().usingRecursiveComparison().isEqualTo(fixes);
        assertThat(lecture().parametres(fixes.locataire())).isEqualTo(new ParametresCoutVue(PolitiqueCoutConvivePopularite.CODE, 1));
    }

    @Test
    default void doitRemplacerLaStrategieSurLaVersionLue() {
        // Arrange
        ParametresCoutConvive fixes = popularite(new LocataireId(UUID.randomUUID()));
        repository().enregistrer(fixes, VersionAgregat.INITIALE);
        ParametresCoutConvive remplaces = fixes.remplacer(PolitiqueCoutConvivePartsEgales.CODE,
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Act
        repository().enregistrer(remplaces, new VersionAgregat(1));

        // Assert
        assertThat(lecture().parametres(fixes.locataire())).isEqualTo(new ParametresCoutVue(PolitiqueCoutConvivePartsEgales.CODE, 2));
    }

    @Test
    default void doitRefuserUnPremierEnregistrementConcurrent() {
        // Arrange
        ParametresCoutConvive fixes = popularite(new LocataireId(UUID.randomUUID()));
        repository().enregistrer(fixes, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> repository().enregistrer(popularite(fixes.locataire()), VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUneVersionLueDepassee() {
        // Arrange
        ParametresCoutConvive fixes = popularite(new LocataireId(UUID.randomUUID()));
        repository().enregistrer(fixes, VersionAgregat.INITIALE);
        ParametresCoutConvive remplaces = fixes.remplacer(PolitiqueCoutConvivePartsEgales.CODE,
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        repository().enregistrer(remplaces, new VersionAgregat(1));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> repository().enregistrer(remplaces, new VersionAgregat(1)));
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        repository().enregistrer(popularite(new LocataireId(UUID.randomUUID())), VersionAgregat.INITIALE);

        // Act
        ParametresCoutVue lus = lecture().parametres(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus.version()).isZero();
    }

    private static ParametresCoutConvive popularite(LocataireId locataire) {
        return ParametresCoutConvive.parDefaut(locataire).remplacer(PolitiqueCoutConvivePopularite.CODE,
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
    }
}
