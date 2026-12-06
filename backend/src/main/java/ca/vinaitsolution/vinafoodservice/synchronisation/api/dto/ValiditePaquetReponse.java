package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.Instant;

/** Instant du téléchargement, échéance des données et durée de vie hors ligne du tenant (heures). */
public record ValiditePaquetReponse(Instant telechargeLe, Instant valideJusquau, int dureeHeures) {
}
