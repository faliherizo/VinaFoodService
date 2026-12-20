package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ValorisationInventairePilotageContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Le contrat de la valorisation de l'inventaire vue du pilotage sur PostgreSQL : journal des mouvements, RLS (VF-51). */
class ValorisationInventairePilotageAdaptateurTest extends IntegrationPostgres implements ValorisationInventairePilotageContrat {

    @Autowired
    private ValorisationInventairePilotage valorisation;

    @Autowired
    private ValorisationInventairePubliee publiee;

    private final JdbcClient base = proprietaire();

    @Override
    public ValorisationInventairePilotage valorisation() {
        return valorisation;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void inscrire(LocataireId locataire, Mouvement mouvement) {
        base.sql("""
                INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                                  auteur, survenu_le)
                VALUES (:t, gen_random_uuid(), :site, gen_random_uuid(), :nature, :quantite, gen_random_uuid(), 1, :valeur, 'essai', :le)
                """).param("t", locataire.valeur()).param("site", mouvement.site()).param("nature", mouvement.nature())
                .param("quantite", mouvement.valeur().signum() < 0 ? BigDecimal.ONE.negate() : BigDecimal.ONE)
                .param("valeur", mouvement.valeur()).param("le", Timestamp.from(mouvement.survenuLe())).update();
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSites() {
        // Arrange
        Set<UUID> sites = IntStream.range(0, ValorisationInventairePubliee.SITES_MAX + 1).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());
        LocataireId locataire = tenant();

        // Act & Assert
        assertThatThrownBy(() -> publiee.valeurs(locataire, sites, FIN)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitNeRienConsommerDansUneFenetreInversee() {
        // Arrange
        LocataireId locataire = tenant();

        // Act
        Map<UUID, BigDecimal> consommees = publiee.consommations(locataire,
                new ValorisationInventairePubliee.Fenetre(Set.of(UUID.randomUUID()), FIN, DEBUT));

        // Assert
        assertThat(consommees).isEmpty();
    }
}
