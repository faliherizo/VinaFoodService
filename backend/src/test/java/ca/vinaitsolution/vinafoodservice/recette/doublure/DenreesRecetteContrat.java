package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link DenreesRecette} (couche anticorruption vers le catalogue), exécuté contre la doublure des essais du bottin et
 * contre l'adaptateur posé sur le port publié du catalogue (LSP). L'isolement des tenants relève du contrat de ce port publié.
 */
public interface DenreesRecetteContrat {

    DenreesRecette denrees();

    /** Fait connaître au catalogue une denrée du tenant de l'essai ({@link #locataire()}) ; rend son identifiant. */
    UUID connaitre(String code, String nom, boolean estActive, Map<UUID, PresenceAllergene> allergenes);

    LocataireId locataire();

    /**
     * Fait connaître une denrée « Poulet » en kg, convertible en {@link #gramme()} (1 g = 0,001 kg), avec 120 kcal pour 100 g ou,
     * si {@code parPortion}, par portion de 250 g.
     */
    UUID connaitreNourrie(boolean parPortion);

    /** Unité « gramme » des conversions de {@link #connaitreNourrie(boolean)}. */
    UUID gramme();

    @Test
    default void doitRendreLesDenreesNutritivesAvecLeursConversionsEtLeursValeurs() {
        // Arrange
        UUID poulet = connaitreNourrie(false);
        UUID lait = connaitre("LAI-0002", "Lait 2 %", true, Map.of());

        // Act
        Map<UUID, DenreeNutritive> nutritives = denrees().denreesNutritives(locataire(), Set.of(poulet, lait, UUID.randomUUID()));

        // Assert
        assertThat(nutritives).containsOnlyKeys(poulet, lait);
        assertThat(nutritives.get(lait).valeurs()).isEmpty();
        DenreeNutritive nourrie = nutritives.get(poulet);
        assertThat(nourrie.nom()).isEqualTo("Poulet");
        assertThat(nourrie.masse(new Quantite(new BigDecimal("1.5"), nourrie.principale()), new UniteId(gramme()))).get()
                .satisfies(masse -> assertThat(masse).isEqualByComparingTo("1500"));
        assertThat(nourrie.valeurs()).get().satisfies(valeurs -> {
            assertThat(valeurs.portion()).isEmpty();
            assertThat(valeurs.quantites().get("ENERGIE")).isEqualByComparingTo("120");
        });
    }

    @Test
    default void doitRendreLaPortionDesValeursDeclareesParPortion() {
        // Arrange
        UUID poulet = connaitreNourrie(true);

        // Act
        DenreeNutritive nourrie = denrees().denreesNutritives(locataire(), Set.of(poulet)).get(poulet);

        // Assert
        assertThat(nourrie.valeurs().flatMap(ValeursDenree::portion)).get().satisfies(portion -> {
            assertThat(portion.valeur()).isEqualByComparingTo("250");
            assertThat(portion.unite()).isEqualTo(new UniteId(gramme()));
        });
    }

    @Test
    default void doitRendreLesDenreesConnuesRetireesComprisesSansLesInconnues() {
        // Arrange
        UUID lait = connaitre("LAI-0002", "Lait 2 %", true, Map.of());
        UUID retiree = connaitre("PRO-0001", "Poulet", false, Map.of());

        // Act
        Map<UUID, DenreeIngredientVue> vues = denrees().denrees(locataire(), Set.of(lait, retiree, UUID.randomUUID()));

        // Assert
        assertThat(vues).containsOnlyKeys(lait, retiree);
        assertThat(vues.get(lait).code()).isEqualTo("LAI-0002");
        assertThat(vues.get(lait).nom()).isEqualTo("Lait 2 %");
        assertThat(vues.get(retiree).estActive()).isFalse();
    }

    @Test
    default void doitRendreLesAllergenesDeclaresAvecLeurPresence() {
        // Arrange
        UUID allergene = UUID.randomUUID();
        UUID lait = connaitre("LAI-0002", "Lait 2 %", true, Map.of(allergene, PresenceAllergene.TRACES));

        // Act
        DenreeIngredientVue vue = denrees().denrees(locataire(), Set.of(lait)).get(lait);

        // Assert
        assertThat(vue.allergenes()).containsExactlyEntriesOf(Map.of(new AllergeneId(allergene), PresenceAllergene.TRACES));
    }

    @Test
    default void doitRendreLesDenreesQuiContiennentLAllergeneMemeEnTraces() {
        // Arrange
        UUID allergene = UUID.randomUUID();
        UUID lait = connaitre("LAI-0002", "Lait 2 %", true, Map.of(allergene, PresenceAllergene.CONTIENT));
        UUID biscuits = connaitre("BIS-0001", "Biscuits", true, Map.of(allergene, PresenceAllergene.TRACES));
        connaitre("PRO-0001", "Poulet", true, Map.of(UUID.randomUUID(), PresenceAllergene.CONTIENT));

        // Act
        Set<UUID> contenant = denrees().contenantAllergene(locataire(), new AllergeneId(allergene));

        // Assert
        assertThat(contenant).containsExactlyInAnyOrder(lait, biscuits);
    }

    @Test
    default void doitProposerLesDenreesActivesParNomOuCodeSansCasseTrieesParNom() {
        // Arrange
        connaitre("ZZ-LAIT", "Yogourt", true, Map.of());
        connaitre("LAI-0002", "Lait 2 %", true, Map.of());
        connaitre("LAI-0003", "Lait retiré", false, Map.of());
        connaitre("PRO-0001", "Poulet", true, Map.of());

        // Act
        var proposees = denrees().rechercher(locataire(), "LAIT");

        // Assert
        assertThat(proposees).extracting(DenreeIngredientVue::nom).containsExactly("Lait 2 %", "Yogourt");
    }

    @Test
    default void doitBornerLesPropositionsAVingt() {
        // Arrange
        IntStream.range(0, 25).forEach(rang -> connaitre("FAR-%04d".formatted(rang), "Farine %02d".formatted(rang), true,
                Map.of()));

        // Act
        var proposees = denrees().rechercher(locataire(), "farine");

        // Assert
        assertThat(proposees).hasSize(20).first().extracting(DenreeIngredientVue::nom).isEqualTo("Farine 00");
    }
}
