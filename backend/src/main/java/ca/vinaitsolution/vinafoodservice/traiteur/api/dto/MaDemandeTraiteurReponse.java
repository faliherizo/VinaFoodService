package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Demande du résident : site, besoin, état ({@code SOUMISE}, {@code PRECISION_DEMANDEE}, {@code ACCEPTEE}, {@code REFUSEE},
 * {@code SERVIE}, {@code ANNULEE}), dernier message du chef (motif d'un refus, précision demandée), instant du dépôt et adresse où
 * le résident est avisé (nulle s'il n'en a pas donné ou si la demande est finale, ADR 0171).
 */
public record MaDemandeTraiteurReponse(UUID id, UUID siteId, String nomSite, UUID typeTraiteurId, LocalDate date, String heure,
                                       int personnes, String lieu, String restrictions, String remarques, String etat, String message,
                                       Instant demandeeLe, String courrielAvis) {
}
