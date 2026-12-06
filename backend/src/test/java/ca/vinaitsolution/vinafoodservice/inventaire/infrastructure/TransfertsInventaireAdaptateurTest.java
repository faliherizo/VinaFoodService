package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionTransfertVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Port publié des transferts sur PostgreSQL réel (VF-23) : positions au coût moyen, bornées à 100 denrées par lecture. */
class TransfertsInventaireAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private TransfertsInventaire transferts;

    @Test
    void doitRendreLeCoutMoyenDUnePositionEtZeroPourUnePositionEpuisee() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID site = UUID.randomUUID();
        UUID farine = UUID.randomUUID();
        UUID lait = UUID.randomUUID();
        Position lieu = new Position(locataire, site);
        mouvement(lieu, farine, "10", "18");
        mouvement(lieu, lait, "2", "3");
        mouvement(lieu, lait, "-2", "-3");

        // Act
        List<PositionTransfertVue> positions = transferts.positions(new LocataireId(locataire), site.toString(), Set.of(farine, lait));

        // Assert
        assertThat(positions).hasSize(2);
        assertThat(positions).filteredOn(position -> position.denreeId().equals(farine)).singleElement()
                .satisfies(position -> assertThat(position.coutMoyen()).isEqualByComparingTo("1.80"));
        assertThat(positions).filteredOn(position -> position.denreeId().equals(lait)).singleElement()
                .satisfies(position -> assertThat(position.coutMoyen()).isZero());
    }

    @Test
    void doitRefuserPlusDeCentDenreesParLecture() {
        // Arrange
        Set<UUID> denrees = IntStream.rangeClosed(0, TransfertsInventaire.LIGNES_MAX).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        String site = UUID.randomUUID().toString();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> transferts.positions(locataire, site, denrees));
    }

    /** Tenant et site où s'écrit un mouvement d'essai. */
    private record Position(UUID locataire, UUID site) {
    }

    /** Entrée si la quantité est positive, sortie par transfert sinon. */
    private static void mouvement(Position position, UUID denree, String quantite, String valeur) {
        String nature = quantite.startsWith("-") ? "TRANSFERT" : "ENTREE";
        proprietaire().sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, :id, :site, :denree, :nature, :quantite::numeric, :unite, 0, :valeur::numeric, 'essai', now())
                """).param("t", position.locataire()).param("id", UUID.randomUUID()).param("site", position.site()).param("denree", denree).param("nature", nature)
                .param("quantite", quantite).param("unite", UUID.randomUUID()).param("valeur", valeur).update();
    }
}
