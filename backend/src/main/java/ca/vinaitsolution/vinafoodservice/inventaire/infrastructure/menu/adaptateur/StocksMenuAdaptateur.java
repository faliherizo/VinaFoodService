package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.menu.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.StocksTheoriques;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;
import ca.vinaitsolution.vinafoodservice.menu.application.port.StocksMenu;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Stock théorique servi à la simulation des menus (VF-20, ADR 0152) : l'inventaire implémente le port du menu, car le menu ne peut
 * dépendre de l'inventaire (l'inventaire lit l'approvisionnement, qui lit les menus publiés : la dépendance inverse ferait un cycle).
 */
@Component
public class StocksMenuAdaptateur implements StocksMenu {

    private final StocksTheoriques stocks;

    public StocksMenuAdaptateur(StocksTheoriques stocks) {
        this.stocks = stocks;
    }

    @Override
    public Map<UUID, BigDecimal> stocks(LocataireId locataire, String site, Set<UUID> denrees) {
        return stocks.stocks(locataire, site, denrees).stream()
                .collect(Collectors.toMap(StockTheoriqueVue::denreeId, StockTheoriqueVue::quantite, BigDecimal::add));
    }
}
