package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Filtres du registre des pertes (paramètres de requête) : site, premier et dernier jour inclus ; page et taille facultatives. */
public record PertesDemande(UUID siteId, LocalDate du, LocalDate au, Integer page, Integer taille) {
}
