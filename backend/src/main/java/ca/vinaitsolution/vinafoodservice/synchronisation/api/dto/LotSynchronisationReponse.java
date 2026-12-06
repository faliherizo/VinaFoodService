package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.List;

/** Résultat de chaque saisie du lot, dans l'ordre reçu. */
public record LotSynchronisationReponse(List<ResultatSynchronisationReponse> resultats) {
}
