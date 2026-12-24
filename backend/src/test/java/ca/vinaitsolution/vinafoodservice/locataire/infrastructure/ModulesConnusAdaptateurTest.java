package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.CatalogueModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.modules.adaptateur.ModulesConnusAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.proprietes.ProprietesModules;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.securite.ReglesAccesOrganisation;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.securite.ReglesAccesReferentiel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Politique d'activation construite du catalogue du code et de la configuration ; configuration erronée refusée au démarrage. */
class ModulesConnusAdaptateurTest {

    private static final CatalogueModules CATALOGUE = new CatalogueModules(List.of(new ReglesAccesReferentiel(), new ReglesAccesOrganisation()));

    @Test
    void doitComposerLaPolitiqueDuCatalogueEtDeLaConfiguration() {
        // Act
        PolitiqueActivationModules politique = new ModulesConnusAdaptateur(CATALOGUE, new ProprietesModules(List.of("referentiel"),
                Map.of("organisation", List.of("referentiel")))).politique();

        // Assert
        assertThat(politique.connus()).containsExactlyInAnyOrder(new CodeModule("referentiel"), new CodeModule("organisation"));
        assertThat(politique.estSocle(new CodeModule("referentiel"))).isTrue();
        assertThat(politique.dependancesDe(new CodeModule("organisation"))).containsExactly(new CodeModule("referentiel"));
    }

    @Test
    void doitRefuserUnModuleInconnuDansLaConfiguration() {
        // Arrange
        ProprietesModules proprietes = new ProprietesModules(List.of("inexistant"), null);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ModulesConnusAdaptateur(CATALOGUE, proprietes)).withMessageContaining("inexistant");
    }

    @Test
    void doitConvertirLaListeStockeeEtAppliquerLesValeursParDefaut() {
        // Act
        Set<String> codes = ListeModulesMappeur.codes(new String[]{"alerte", "buanderie"});

        // Assert
        assertThat(codes).containsExactlyInAnyOrder("alerte", "buanderie");
        assertThat(ListeModulesMappeur.codes(new String[0])).isEmpty();
        assertThat(ListeModulesMappeur.colonne(List.of("buanderie", "alerte"))).containsExactly("alerte", "buanderie");
        assertThat(new ProprietesModules(null, null)).isEqualTo(new ProprietesModules(List.of(), Map.of()));
    }
}
