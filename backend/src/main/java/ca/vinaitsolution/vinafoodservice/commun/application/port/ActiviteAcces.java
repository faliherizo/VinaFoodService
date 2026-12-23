package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Optional;

/**
 * Activité d'un sujet consignée au journal des accès depuis un instant (ADR 0196) : port commun publié par {@code identite}, comme
 * {@link StocksInventaire} l'est par {@code inventaire} ; déclaré dans {@code identite}, il fermerait le cycle identite → notification
 * → incident → identite. Lu sous la portée du tenant : un autre tenant ne compte rien.
 */
public interface ActiviteAcces {

    /** Entrées du genre pour ce sujet depuis l'instant (inclus), et la plus ancienne d'entre elles. */
    Constat constater(LocataireId locataire, String sujet, ActiviteAccesConsignee.Genre genre, Instant depuis);

    /** Nombre d'entrées et instant de la première ; absent si aucune. */
    record Constat(long nombre, Optional<Instant> premiere) {
    }
}
