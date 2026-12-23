package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.AbstractHttpMessageConverter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dates plausibles (écarts E-08, E-17) et convertisseurs de la couche Web (écart E-18). */
class DatesPlausiblesTest {

    private final JsonMapper lecteur = JsonMapper.builder().addModule(DatesPlausibles.module()).build();

    @ParameterizedTest
    @CsvSource({"1800-01-01,true", "2200-12-31,true", "1799-12-31,false", "2201-01-01,false"})
    void doitBornerLesAnnees(String jour, boolean estPlausible) {
        // Act
        boolean resultat = DatesPlausibles.estPlausible(LocalDate.parse(jour));

        // Assert
        assertThat(resultat).isEqualTo(estPlausible);
    }

    @Test
    void doitLireLesDatesPlausiblesDUnCorps() {
        // Act
        Map<String, Object> lues = Map.of("jour", lecteur.readValue("\"2026-03-01\"", LocalDate.class),
                "moment", lecteur.readValue("\"2026-03-01T08:00:00\"", LocalDateTime.class),
                "instant", lecteur.readValue("\"2026-03-01T13:00:00Z\"", Instant.class));

        // Assert
        assertThat(lues).containsEntry("jour", LocalDate.parse("2026-03-01")).containsEntry("instant", Instant.parse("2026-03-01T13:00:00Z"));
    }

    @Test
    void doitLaisserPasserUneDateNulle() {
        // Act
        Map<String, LocalDate> lues = lecteur.readValue("{\"jour\": null}", new TypeReference<>() { });

        // Assert
        assertThat(lues).containsEntry("jour", null);
    }

    @Test
    void doitLireUneDateVideCommeAbsenteSansLaBorner() {
        // Act
        LocalDate jour = lecteur.readValue("\"\"", LocalDate.class);

        // Assert
        assertThat(jour).isNull();
    }

    @ParameterizedTest
    @CsvSource({"'\"+999999999-12-31\"',java.time.LocalDate", "'\"-999999999-01-01T00:00:00\"',java.time.LocalDateTime",
        "'\"+100000-01-01T00:00:00Z\"',java.time.Instant"})
    void doitRefuserUneDateInvraisemblableDansUnCorps(String json, Class<?> type) {
        // Act & Assert
        assertThatThrownBy(() -> lecteur.readValue(json, type)).isInstanceOf(MismatchedInputException.class)
                .hasMessageContaining("Date invraisemblable");
    }

    @Test
    void doitConvertirUnParametreDeDatePlausible() {
        // Act
        LocalDate jour = DatesPlausibles.convertisseurJour().convert(" 2026-03-01 ");

        // Assert
        assertThat(jour).isEqualTo(LocalDate.parse("2026-03-01"));
    }

    @Test
    void doitRefuserUnParametreDeDateInvraisemblable() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> DatesPlausibles.convertisseurJour().convert("+999999999-12-31"));
    }

    @Test
    void doitRefuserUnTypeDeDateNonPrisEnCharge() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> DatesPlausibles.estPlausible(ZonedDateTime.parse("2026-03-01T00:00:00Z")));
    }

    @Test
    void doitReconnaitreUnConvertisseurYaml() {
        // Arrange
        AbstractHttpMessageConverter<String> yaml = new StringHttpMessageConverter(StandardCharsets.UTF_8);
        yaml.setSupportedMediaTypes(List.of(MediaType.parseMediaType("application/yaml")));

        // Act
        boolean estYaml = ConvertisseursWeb.estYaml(yaml);

        // Assert
        assertThat(estYaml).isTrue();
        assertThat(ConvertisseursWeb.estYaml(new StringHttpMessageConverter())).isFalse();
    }
}
