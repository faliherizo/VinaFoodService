package ca.vinaitsolution.vinafoodservice.organisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.service.FermetureSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class FermetureSiteTest {

    private static final LocalDate FERMETURE = LocalDate.parse("2027-03-31");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationId site = new InstallationId(UUID.randomUUID());

    @Test
    void doitTerminerLeJourDeLaFermetureLesAffectationsOuvertes() {
        // Arrange
        AffectationSite ouverte = affectation("2026-01-01", null);

        // Act
        List<AffectationSite> aTerminer = FermetureSite.affectationsATerminer(FERMETURE, List.of(ouverte));

        // Assert
        assertThat(aTerminer).singleElement().satisfies(terminee -> {
            assertThat(terminee.id()).isEqualTo(ouverte.id());
            assertThat(terminee.periode().fin()).contains(FERMETURE);
        });
    }

    @ParameterizedTest
    @CsvSource({"2026-01-01, 2026-06-01", "2026-01-01, 2027-03-31"})
    void doitLaisserTellesQuellesLesAffectationsTermineesAuPlusTardLeJourDeFermeture(String debut, String fin) {
        // Arrange
        AffectationSite terminee = affectation(debut, fin);

        // Act
        List<AffectationSite> aTerminer = FermetureSite.affectationsATerminer(FERMETURE, List.of(terminee));

        // Assert
        assertThat(aTerminer).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(value = {"2027-03-31, NULL", "2027-05-01, 2027-06-01", "2026-01-01, 2027-04-01"}, nullValues = "NULL")
    void doitRefuserUneFermetureQuUneAffectationDepasse(String debut, String fin) {
        // Arrange
        List<AffectationSite> duSite = List.of(affectation("2026-01-01", null), affectation(debut, fin));

        // Act & Assert
        assertThatExceptionOfType(FermetureRefusee.class)
                .isThrownBy(() -> FermetureSite.affectationsATerminer(FERMETURE, duSite))
                .extracting(FermetureRefusee::code).isEqualTo(FermetureRefusee.CODE);
    }

    @Test
    void doitNeRienTerminerSurUnSiteSansAffectation() {
        // Act
        List<AffectationSite> aTerminer = FermetureSite.affectationsATerminer(FERMETURE, List.of());

        // Assert
        assertThat(aTerminer).isEmpty();
    }

    private AffectationSite affectation(String debut, String fin) {
        return new AffectationSite(new AffectationId(UUID.randomUUID()), locataire, new PartenaireId(UUID.randomUUID()), site,
                OrganisationFabrique.periode(debut, Optional.ofNullable(fin).orElse(null)));
    }
}
