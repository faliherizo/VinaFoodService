package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.gabarit.adaptateur;

import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels.Gabarit;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-00b, CA-6 : les tenants de démonstration portent exactement le gabarit livré. Le changeset est généré par
 * {@code scripts/generer_demo_gabarit.py} ; ce test échoue tant qu'il n'a pas été régénéré après une modification du gabarit.
 */
class PariteDemoGabaritTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void doitPorterChaqueCatalogueEtChaqueValeurDuGabaritPourLesDeuxTenantsDeDemonstration() throws IOException {
        // Arrange
        Gabarit gabarit = new GabaritsReferentielsJsonAdaptateur(JSON).charger("services-alimentaires").orElseThrow();
        String demo = lire("db/changelog/referentiel/demo-gabarit.sql");

        // Act
        long changesets = demo.lines().filter(ligne -> ligne.startsWith("--changeset ")).count();

        // Assert
        assertThat(changesets).isEqualTo(2);
        assertThat(demo).contains("Gabarit « services-alimentaires » v" + gabarit.version());
        gabarit.catalogues().forEach(type -> {
            assertThat(occurrences(demo, "('" + type.code() + "', " + libelles(type.libelles()) + ")")).isEqualTo(2);
            for (int rang = 0; rang < type.valeurs().size(); rang++) {
                var valeur = type.valeurs().get(rang);
                assertThat(occurrences(demo, "('" + type.code() + "', '" + valeur.code() + "', " + libelles(valeur.libelles()) + ", "
                        + (rang + 1) * 10 + ")")).as(type.code() + "/" + valeur.code()).isEqualTo(2);
            }
        });
    }

    /** Même forme que le générateur : JSON compact, fr-CA puis en-CA, apostrophes doublées. */
    private static String libelles(Map<String, String> parLangue) {
        Map<String, String> ordonnes = new TreeMap<>((a, b) -> a.equals("fr-CA") ? -1 : b.equals("fr-CA") ? 1 : a.compareTo(b));
        ordonnes.putAll(parLangue);
        String json = JSON.writeValueAsString(ordonnes).replace("\":\"", "\": \"").replace("\",\"", "\", \"");
        return "'" + json.replace("'", "''") + "'";
    }

    private static int occurrences(String texte, String motif) {
        int compte = 0;
        for (int depuis = texte.indexOf(motif); depuis >= 0; depuis = texte.indexOf(motif, depuis + 1)) {
            compte++;
        }
        return compte;
    }

    private static String lire(String ressource) throws IOException {
        try (InputStream source = PariteDemoGabaritTest.class.getClassLoader().getResourceAsStream(ressource)) {
            return new String(source.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
