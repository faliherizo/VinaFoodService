package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Demande d'un site, pour l'examen : type, moment, personnes, nom affiché du demandeur (nul si inconnu), état, dépôt, et si le
 * résident est avisé par courriel (jamais son adresse, ADR 0171).
 */
public record DemandeTraiteurSiteReponse(UUID id, UUID typeTraiteurId, LocalDate date, String heure, int personnes, String demandeur,
                                         String etat, Instant demandeeLe, boolean avisCourriel) {
}
