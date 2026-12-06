package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.menu.adaptateur.StocksMenuAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Stock théorique servi par l'inventaire à la simulation des menus (VF-20, ADR 0152) : cumul par denrée, site transmis tel quel. */
class StocksMenuAdaptateurTest {

    private static final UUID POULET = UUID.randomUUID();
    private static final UUID RIZ = UUID.randomUUID();

    @Test
    void doitCumulerLeStockTheoriqueParDenreeDuSiteDemande() {
        // Arrange
        List<String> sites = new ArrayList<>();
        StocksMenuAdaptateur stocks = new StocksMenuAdaptateur((locataire, site, denrees) -> {
            sites.add(site);
            return List.of(new StockTheoriqueVue(POULET, new BigDecimal("1.5")), new StockTheoriqueVue(POULET, new BigDecimal("0.5")),
                    new StockTheoriqueVue(RIZ, new BigDecimal("3")));
        });

        // Act
        Map<UUID, BigDecimal> lus = stocks.stocks(new LocataireId(UUID.randomUUID()), "site-nord", Set.of(POULET, RIZ));

        // Assert
        assertThat(lus).containsOnlyKeys(POULET, RIZ);
        assertThat(lus.get(POULET)).isEqualByComparingTo("2.0");
        assertThat(sites).containsExactly("site-nord");
    }
}
