package ca.vinaitsolution.vinafoodservice.finance.api.dto;

/** Facteurs du prévisionnel calculé (ADR 0104) : présences prévues et repas ou recettes que le calcul n'a pas pu chiffrer. */
public record FacteursPrevisionnelReponse(int presences, int repasSansMenu, int repasSansPrevision, int recettesNonChiffrees, int coutsPartiels) {
}
