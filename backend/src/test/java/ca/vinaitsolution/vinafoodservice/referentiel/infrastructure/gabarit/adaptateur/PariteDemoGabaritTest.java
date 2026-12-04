package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.gabarit.adaptateur;

import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritVue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-00b, CA-6 : les deux tenants de démonstration portent exactement le gabarit livré. Le changeset est généré par
 * {@code scripts/generer_demo_gabarit.py} ; une entrée échoue tant qu'il n'a pas été régénéré après une modification du gabarit.
 */
class PariteDemoGabaritTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final GabaritVue GABARIT = new GabaritsReferentielsJsonAdaptateur(JSON).charger("services-alimentaires").orElseThrow();
    private static final String DEMO = lire("db/changelog/referentiel/demo-gabarit.sql");
    private static final int TENANTS_DE_DEMONSTRATION = 2;

    static Stream<Arguments> catalogues() {
        return GABARIT.catalogues().stream().map(type -> Arguments.of(type.code(), "('" + type.code() + "', " + libelles(type.libelles())
                + ")"));
    }

    static Stream<Arguments> valeurs() {
        return GABARIT.catalogues().stream().flatMap(type -> IntStream.range(0, type.valeurs().size()).mapToObj(rang -> Arguments.of(
                type.code() + "/" + type.valeurs().get(rang).code(), "('" + type.code() + "', '" + type.valeurs().get(rang).code() + "', "
                        + libelles(type.valeurs().get(rang).libelles()) + ", " + (rang + 1) * 10 + ")")));
    }

    @Test
    void doitDeclarerLaVersionDuGabaritPourChaqueTenantDeDemonstration() {
        // Act
        long changesets = occurrences("Gabarit « services-alimentaires » v" + GABARIT.version());

        // Assert
        assertThat(changesets).isEqualTo(TENANTS_DE_DEMONSTRATION);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalogues")
    void doitPorterChaqueCatalogueDuGabarit(String type, String ligne) {
        // Act
        long presences = occurrences(ligne);

        // Assert
        assertThat(presences).isEqualTo(TENANTS_DE_DEMONSTRATION);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("valeurs")
    void doitPorterChaqueValeurDuGabaritDansSonOrdre(String valeur, String ligne) {
        // Act
        long presences = occurrences(ligne);

        // Assert
        assertThat(presences).isEqualTo(TENANTS_DE_DEMONSTRATION);
    }

    /** Même forme que le générateur : JSON en fr-CA puis en-CA, séparateurs « : » et « , » suivis d'une espace, apostrophes doublées. */
    private static String libelles(Map<String, String> parLangue) {
        String json = "{\"fr-CA\": " + JSON.writeValueAsString(parLangue.get("fr-CA")) + ", \"en-CA\": "
                + JSON.writeValueAsString(parLangue.get("en-CA")) + "}";
        return "'" + json.replace("'", "''") + "'";
    }

    private static long occurrences(String motif) {
        return DEMO.lines().filter(ligne -> ligne.contains(motif)).count();
    }

    private static String lire(String ressource) {
        try (InputStream source = PariteDemoGabaritTest.class.getClassLoader().getResourceAsStream(ressource)) {
            return new String(source.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException illisible) {
            throw new UncheckedIOException(illisible);
        }
    }
}
