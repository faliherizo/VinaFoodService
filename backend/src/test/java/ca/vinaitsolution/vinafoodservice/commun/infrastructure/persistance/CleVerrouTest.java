package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Le texte des clés est figé : deux versions de l'API en service ensemble doivent se bloquer l'une l'autre. */
class CleVerrouTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-000000000001"));
    private static final UUID OBJET = UUID.fromString("0f3c2b1a-0000-4000-8000-000000000002");

    @Test
    void doitNommerLUsagePuisLeTenant() {
        // Act
        CleVerrou cle = CleVerrou.duTenant("integration.lot_reprise", LOCATAIRE);

        // Assert
        assertThat(cle.valeur()).isEqualTo("integration.lot_reprise:0f3c2b1a-0000-4000-8000-000000000001");
    }

    @Test
    void doitNommerLUsageLeTenantPuisLObjet() {
        // Act
        CleVerrou cle = CleVerrou.deLObjet("finance.achat", LOCATAIRE, OBJET);

        // Assert
        assertThat(cle.valeur()).isEqualTo("finance.achat:0f3c2b1a-0000-4000-8000-000000000001:0f3c2b1a-0000-4000-8000-000000000002");
    }
}
