package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.StocksInventaire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.StocksTheoriques;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Le stock théorique publié par le module (VF-11, CA-13) exposé par le port commun lu par l'approvisionnement (VF-10, ADR 0130). */
@Component
public class StocksInventaireAdaptateur implements StocksInventaire {

    private final StocksTheoriques stocks;

    public StocksInventaireAdaptateur(StocksTheoriques stocks) {
        this.stocks = stocks;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, BigDecimal> stocks(LocataireId locataire, String siteId, Set<UUID> denrees) {
        return stocks.stocks(locataire, siteId, denrees).stream()
                .collect(Collectors.toMap(StockTheoriqueVue::denreeId, StockTheoriqueVue::quantite));
    }
}
