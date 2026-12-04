package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.util.UUID;

/** Résultat d'un chargement : la liste, son état et ses compteurs. */
public record ListePrixChargeeReponse(UUID id, String etat, int nombreLignes, int enQuarantaine, int enErreur) {
}
