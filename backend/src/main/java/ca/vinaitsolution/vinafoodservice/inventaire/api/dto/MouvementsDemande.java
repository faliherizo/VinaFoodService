package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Filtres du journal des mouvements (paramètres de requête) : denrée, jours de début et de fin, page et taille. */
public record MouvementsDemande(UUID denreeId, LocalDate du, LocalDate au, Integer page, Integer taille) {
}
