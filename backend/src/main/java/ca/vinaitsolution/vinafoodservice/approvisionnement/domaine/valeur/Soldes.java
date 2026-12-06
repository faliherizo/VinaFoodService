package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Ce qui se retranche du besoin des menus, par denrée et en unité principale : le stock disponible au site et les quantités déjà
 * commandées, en attente de réception. Une denrée absente compte pour zéro.
 */
public record Soldes(Map<DenreeId, BigDecimal> stocks, Map<DenreeId, BigDecimal> enAttente) {

    public static final Soldes AUCUN = new Soldes(Map.of(), Map.of());

    public Soldes {
        stocks = Map.copyOf(stocks);
        enAttente = Map.copyOf(enAttente);
    }

    public BigDecimal stock(DenreeId denree) {
        return stocks.getOrDefault(denree, BigDecimal.ZERO);
    }

    public BigDecimal attendu(DenreeId denree) {
        return enAttente.getOrDefault(denree, BigDecimal.ZERO);
    }
}
