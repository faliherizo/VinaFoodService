package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.UUID;

/** Résultat du chargement d'une liste de prix : identifiant, état et compteurs, annoncés à l'écran. */
public record ListePrixChargeeVue(UUID id, String etat, int nombreLignes, int enQuarantaine, int enErreur) {
}
