package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.gabarit.adaptateur;

import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueGabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurGabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Gabarit livré {@code services-alimentaires} (VF-00b, CA-2) et lecture bornée au classpath (OWASP A08). */
class GabaritsReferentielsJsonAdaptateurTest {

    /** Les 23 types de 08_referentiels_dynamiques.md §2, dans l'ordre du document. */
    private static final List<String> TYPES = List.of("type-site", "type-lieu-stockage", "categorie-denree", "unite-mesure", "allergene",
            "type-repas", "type-plat", "famille-aliment", "accord-accompagnement", "intervalle-cout", "journee-thematique", "saison",
            "type-travaux", "type-evenement", "etat-qualite-reception", "motif-retour", "categorie-perte", "cause-perte",
            "type-demande-traiteur", "type-alerte", "periodicite", "ustensile-service", "type-charge-interne");

    private final GabaritsReferentielsJsonAdaptateur gabarits = new GabaritsReferentielsJsonAdaptateur(JsonMapper.builder().build());

    @Test
    void doitLivrerLesVingtTroisTypesDesServicesAlimentaires() {
        // Act
        GabaritVue gabarit = gabarits.charger("services-alimentaires").orElseThrow();

        // Assert
        assertThat(gabarit.code()).isEqualTo("services-alimentaires");
        assertThat(gabarit.version()).isEqualTo(1);
        assertThat(gabarit.catalogues()).extracting(CatalogueGabaritVue::code).containsExactlyElementsOf(TYPES);
    }

    @Test
    void doitDonnerAChaqueTypeDesValeursUniquesValidesEtBilingues() {
        // Act
        GabaritVue gabarit = gabarits.charger("services-alimentaires").orElseThrow();

        // Assert
        assertThat(gabarit.catalogues()).allSatisfy(type -> {
            assertThat(new CodeCatalogue(type.code())).isNotNull();
            verifierBilingue(new Libelles(type.libelles()));
            assertThat(type.valeurs()).isNotEmpty().extracting(ValeurGabaritVue::code).doesNotHaveDuplicates();
            assertThat(type.valeurs()).allSatisfy(valeur -> {
                assertThat(new CodeValeur(valeur.code())).isNotNull();
                verifierBilingue(new Libelles(valeur.libelles()));
            });
        });
    }

    @Test
    void doitProposerLesOnzeAllergenesPrioritairesEtLesSourcesDeGluten() {
        // Act
        CatalogueGabaritVue allergenes = gabarits.charger("services-alimentaires").orElseThrow().catalogues().get(4);

        // Assert
        assertThat(allergenes.valeurs()).extracting(ValeurGabaritVue::code).containsExactly("ARACHIDES", "NOIX", "SESAME", "LAIT", "OEUFS",
                "POISSON", "CRUSTACES_MOLLUSQUES", "SOJA", "BLE_TRITICALE", "MOUTARDE", "SULFITES", "GLUTEN");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"inexistant", "../application", "services-alimentaires.json", "Services-Alimentaires", ""})
    void doitNeRienRendrePourUnCodeAbsentOuHorsFormat(String code) {
        // Act
        Optional<GabaritVue> trouve = gabarits.charger(code);

        // Assert
        assertThat(trouve).isEmpty();
    }

    @Test
    void doitEchouerSurUnGabaritMalformePlutotQueDeLeTronquer() {
        // Arrange
        GabaritsReferentielsJsonAdaptateur malforme = new GabaritsReferentielsJsonAdaptateur(JsonMapper.builder().build()) {
            @Override
            InputStream ouvrir(String ressource) {
                return new ByteArrayInputStream("{\"code\": \"x\", \"catalogues\": [".getBytes(StandardCharsets.UTF_8));
            }
        };

        // Act & Assert
        assertThatExceptionOfType(JacksonException.class).isThrownBy(() -> malforme.charger("services-alimentaires"));
    }

    private static void verifierBilingue(Libelles libelles) {
        assertThat(libelles.parLangue()).containsOnlyKeys("fr-CA", "en-CA");
    }
}
