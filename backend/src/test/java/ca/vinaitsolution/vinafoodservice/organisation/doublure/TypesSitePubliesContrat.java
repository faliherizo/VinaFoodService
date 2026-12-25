package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesSitePublies;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port publié {@link TypesSitePublies} (VF-90), joué contre l'adaptateur et contre la doublure : un tenant qui a désigné
 * son catalogue des types de site en lit les valeurs, retirées comprises ; un tenant sans désignation n'en lit aucune.
 */
public interface TypesSitePubliesContrat {

    LocataireId AVEC_DESIGNATION = new LocataireId(UUID.fromString("00000000-0000-4000-8000-0000000090a1"));
    LocataireId SANS_DESIGNATION = new LocataireId(UUID.fromString("00000000-0000-4000-8000-0000000090a2"));
    TypeStructureVue CAMP_ELOIGNE = new TypeStructureVue(UUID.fromString("00000000-0000-4000-8000-0000000090b1"), "CAMP",
            Map.of("fr-CA", "Camp éloigné"), true);
    TypeStructureVue CAFETERIA_RETIREE = new TypeStructureVue(UUID.fromString("00000000-0000-4000-8000-0000000090b2"), "CAFE",
            Map.of("fr-CA", "Cafétéria"), false);

    /** Port préparé : {@link #AVEC_DESIGNATION} a désigné un catalogue qui porte {@link #CAMP_ELOIGNE} et {@link #CAFETERIA_RETIREE}. */
    TypesSitePublies typesSite();

    @Test
    default void doitLireLesTypesDeSiteDuCatalogueDesigneRetiresCompris() {
        // Arrange
        TypesSitePublies port = typesSite();

        // Act
        List<TypeStructureVue> types = port.typesSite(AVEC_DESIGNATION);

        // Assert
        assertThat(types).containsExactlyInAnyOrder(CAMP_ELOIGNE, CAFETERIA_RETIREE);
    }

    @Test
    default void doitNeRienLireSansCatalogueDesigne() {
        // Arrange
        TypesSitePublies port = typesSite();

        // Act
        List<TypeStructureVue> types = port.typesSite(SANS_DESIGNATION);

        // Assert
        assertThat(types).isEmpty();
    }
}
