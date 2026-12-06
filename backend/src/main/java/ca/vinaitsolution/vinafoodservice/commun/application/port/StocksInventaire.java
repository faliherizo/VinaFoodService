package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stock théorique d'un site par denrée, dans l'unité principale (EF-33) : port commun publié par {@code inventaire}, comme
 * {@link DenombrementSites} l'est par {@code organisation} (ADR 0130). Déclaré dans {@code inventaire}, il fermerait le cycle
 * approvisionnement → inventaire → approvisionnement, l'inventaire étant abonné à la réception attestée. Une denrée sans mouvement au
 * site est absente ; un site inconnu ou d'un autre tenant ne rend rien.
 */
public interface StocksInventaire {

    /** Au plus {@value #DENREES_MAX} denrées par lecture. */
    int DENREES_MAX = 6_000;

    /**
     * @param siteId identifiant (UUID textuel) du site
     * @throws IllegalArgumentException au-delà de {@value #DENREES_MAX} denrées (jamais une lecture tronquée)
     */
    @ReferentielBorne
    Map<UUID, BigDecimal> stocks(LocataireId locataire, String siteId, Set<UUID> denrees);
}
