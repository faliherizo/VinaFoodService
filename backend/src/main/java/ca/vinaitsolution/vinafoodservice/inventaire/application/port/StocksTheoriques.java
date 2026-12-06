package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-11, CA-13) : le stock théorique d'un site (EF-33) pour des denrées, dans leur unité principale.
 * Le port de lecture du stock disponible d'{@code approvisionnement} (VF-09) le lira après fusion. Une denrée sans mouvement au site
 * est absente (stock nul) ; un site inconnu ou d'un autre tenant ne rend rien.
 */
public interface StocksTheoriques {

    /** Au plus {@value #DENREES_MAX} denrées. */
    int DENREES_MAX = 6_000;

    /**
     * @param siteId identifiant (UUID textuel) du site
     * @throws IllegalArgumentException au-delà de {@value #DENREES_MAX} denrées (jamais une liste tronquée)
     */
    @ReferentielBorne
    List<StockTheoriqueVue> stocks(LocataireId locataire, String siteId, Set<UUID> denrees);
}
