package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.menu.application.commande.DefinirRegleCommande;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Accords proscrits saisis pour une règle de composition : un accord absent ou à moitié saisi rend le paramètre « accords » incomplet. */
class ParametresRegleSaisisTest {

    private static final UUID VOLAILLE = UUID.randomUUID();
    private static final UUID BOEUF = UUID.randomUUID();

    static Stream<Arguments> accordsIncomplets() {
        return Stream.of(
                Arguments.of("accord absent", (DefinirRegleCommande.AccordSaisi) null),
                Arguments.of("première famille absente", new DefinirRegleCommande.AccordSaisi(null, BOEUF)),
                Arguments.of("seconde famille absente", new DefinirRegleCommande.AccordSaisi(VOLAILLE, null)));
    }

    private static DefinirRegleCommande.Parametres avecAccords(List<DefinirRegleCommande.AccordSaisi> accords) {
        return new DefinirRegleCommande.Parametres(Set.of(), accords, Optional.empty(), Set.of(), Set.of());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("accordsIncomplets")
    void doitTenirLesAccordsPourIncompletsQuandUnAccordEstAbsentOuAMoitieSaisi(String cas, DefinirRegleCommande.AccordSaisi accord) {
        // Arrange
        DefinirRegleCommande.Parametres parametres = avecAccords(Arrays.asList(new DefinirRegleCommande.AccordSaisi(VOLAILLE, BOEUF), accord));

        // Act
        Set<Parametre> incomplets = parametres.incomplets();

        // Assert
        assertThat(incomplets).containsExactly(Parametre.ACCORDS);
    }

    @Test
    void doitTenirPourCompletsDesAccordsEntierementSaisis() {
        // Arrange
        DefinirRegleCommande.Parametres parametres = avecAccords(List.of(new DefinirRegleCommande.AccordSaisi(VOLAILLE, BOEUF)));

        // Act
        Set<Parametre> incomplets = parametres.incomplets();

        // Assert
        assertThat(incomplets).isEmpty();
    }
}
