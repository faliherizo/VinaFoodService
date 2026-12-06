package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;

import java.math.BigDecimal;
import java.util.UUID;

/** Somme des quantités et des valeurs d'une denrée pour une nature et un signe, sur une période. */
public record BilanLuVue(UUID denreeId, NatureMouvement nature, int signe, BigDecimal quantite, BigDecimal valeur) {
}
