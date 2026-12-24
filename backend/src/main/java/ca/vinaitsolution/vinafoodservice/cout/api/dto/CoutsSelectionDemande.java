package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Paramètres de requête des coûts d'une page du bottin : site (requis), date des prix (le jour si absente), recettes (1 à 100). */
public record CoutsSelectionDemande(UUID siteId, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, List<UUID> recetteId) {
}
