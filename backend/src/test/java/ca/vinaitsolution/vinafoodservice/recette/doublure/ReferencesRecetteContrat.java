package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette.Usage;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link ReferencesRecette} (couche anticorruption vers les référentiels), exécuté contre la doublure et contre
 * l'adaptateur sur PostgreSQL (LSP) : sans désignation, aucun usage n'a de valeur ; une valeur désignée pour un usage y figure, en
 * vigueur, avec son code, et ne déborde sur aucun autre usage.
 */
public interface ReferencesRecetteContrat {

    ReferencesRecette references();

    LocataireId locataire();

    /** Désigne pour cet usage un catalogue du tenant de l'essai, qui reçoit une valeur en vigueur de ce code ; rend son identifiant. */
    UUID designer(Usage usage, String code) throws Exception;

    @ParameterizedTest
    @EnumSource(Usage.class)
    default void doitNeRienRendreSansDesignation(Usage usage) {
        // Act
        var valeurs = references().valeurs(locataire(), usage);

        // Assert
        assertThat(valeurs).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Usage.class)
    default void doitRendreLaValeurDesigneeEnVigueurSansDeborderSurLesAutresUsages(Usage usage) throws Exception {
        // Arrange
        UUID valeur = designer(usage, code(usage));

        // Act
        var valeurs = references().valeurs(locataire(), usage);

        // Assert
        assertThat(valeurs).filteredOn(vue -> vue.id().equals(valeur)).singleElement().satisfies(vue -> {
            assertThat(vue.code()).isEqualTo(code(usage));
            assertThat(vue.estEnVigueur()).isTrue();
        });
        assertThat(references().enVigueur(locataire(), usage)).contains(valeur);
        assertThat(Arrays.stream(Usage.values()).filter(autre -> autre != usage)
                .flatMap(autre -> references().valeurs(locataire(), autre).stream()).map(ReferenceRecetteVue::id)).doesNotContain(valeur);
    }

    private static String code(Usage usage) {
        return "V-" + usage.name();
    }
}
