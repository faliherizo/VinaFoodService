package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;

import java.math.BigDecimal;

/** Compte validé : denrée connue, quantité positive ou nulle dans son unité principale. */
public record ComptageValidee(DenreeInventaireVue denree, BigDecimal quantite) {
}
