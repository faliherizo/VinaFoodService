package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Port publié des réceptions (VF-21) : borné, sans requête pour une demande vide, muet sur une commande inconnue. */
class ReceptionsPublieesAdaptateurTest extends IntegrationPostgres {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @Autowired
    private ReceptionsPubliees receptions;

    @Test
    void doitNeRienLirePourAucuneCommande() {
        // Act
        var commandes = receptions.commandes(LOCATAIRE, Set.of());

        // Assert
        assertThat(commandes).isEmpty();
    }

    @Test
    void doitTaireUneCommandeInconnue() {
        // Act
        var commande = receptions.commande(LOCATAIRE, "C-2099-0001");

        // Assert
        assertThat(commande).isEmpty();
    }

    @Test
    void doitRefuserUneLectureAuDelaDuPlafondPlutotQueLaTronquer() {
        // Arrange
        Set<UUID> commandes = Stream.generate(UUID::randomUUID).limit(ReceptionsPubliees.COMMANDES_MAX + 1L).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> receptions.commandes(LOCATAIRE, commandes));
    }
}
