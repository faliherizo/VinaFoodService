package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.LocalDate;

/** Filtres du journal (paramètres de requête) : famille, objet, acteur, période, page et taille. */
public record JournalDemande(String famille, String objet, String acteur, LocalDate debut, LocalDate fin, Integer page, Integer taille) {
}
