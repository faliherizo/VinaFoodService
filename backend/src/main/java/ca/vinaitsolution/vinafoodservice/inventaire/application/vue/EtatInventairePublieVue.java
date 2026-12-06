package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * État publié de l'inventaire d'un site (VF-25) : valeur du stock, denrées en stock, denrées au stock théorique négatif et denrées
 * dont l'écart au dernier compte dépasse le seuil du tenant.
 */
public record EtatInventairePublieVue(UUID siteId, BigDecimal valeur, long nombreDenrees, long nombreNegatifs, long nombreHorsSeuil) {

    public EtatInventairePublieVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(valeur, "valeur");
    }
}
