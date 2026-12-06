package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Inventaire d'un site lu pour un tableau de bord : valeur du stock, denrées en stock, denrées au stock théorique négatif et
 * denrées dont l'écart au dernier compte dépasse le seuil du tenant.
 */
public record EtatInventairePilotageVue(UUID siteId, BigDecimal valeur, long nombreDenrees, Surveillance surveillance) {

    /** Denrées à surveiller : stock négatif, écart hors seuil. */
    public record Surveillance(long nombreNegatifs, long nombreHorsSeuil) {
    }

    public EtatInventairePilotageVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(surveillance, "surveillance");
    }
}
