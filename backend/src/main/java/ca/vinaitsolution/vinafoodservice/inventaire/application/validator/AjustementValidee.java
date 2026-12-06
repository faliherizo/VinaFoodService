package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;

import java.math.BigDecimal;

/** Ajustement validé : denrée active, quantité non nulle dans son unité principale, motif en vigueur et commentaire. */
public record AjustementValidee(DenreeInventaireVue denree, BigDecimal quantite, Motif motif) {
}
