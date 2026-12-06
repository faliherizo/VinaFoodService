package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Port publié des prix convenus (VF-21) : borné, et sans requête pour une demande vide. */
class PrixConvenusPubliesAdaptateurTest extends IntegrationPostgres {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final PrixConvenusPublies.Achat ACHAT = new PrixConvenusPublies.Achat(UUID.randomUUID(), UUID.randomUUID(),
            LocalDate.of(2026, 11, 30));

    @Autowired
    private PrixConvenusPublies convenus;

    @Test
    void doitNeRienLirePourAucunArticle() {
        // Act
        var prix = convenus.prixConvenus(LOCATAIRE, ACHAT, Set.of());

        // Assert
        assertThat(prix).isEmpty();
    }

    @Test
    void doitRefuserUneLectureAuDelaDuPlafondPlutotQueLaTronquer() {
        // Arrange
        Set<UUID> articles = Stream.generate(UUID::randomUUID).limit(PrixConvenusPublies.ARTICLES_MAX + 1L).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> convenus.prixConvenus(LOCATAIRE, ACHAT, articles));
    }
}
