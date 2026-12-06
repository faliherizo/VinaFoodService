package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.time.LocalDate;

/** Filtres du bilan (paramètres de requête) : jours de début et de fin, page et taille. */
public record BilanDemande(LocalDate du, LocalDate au, Integer page, Integer taille) {
}
