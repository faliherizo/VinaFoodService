package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Nouvelle cédule d'un contingent : site, jours présents, jours absents, première arrivée. */
public record NouvelleCeduleDemande(UUID siteId, Integer joursPresents, Integer joursAbsents, LocalDate premiereArrivee) {
}
