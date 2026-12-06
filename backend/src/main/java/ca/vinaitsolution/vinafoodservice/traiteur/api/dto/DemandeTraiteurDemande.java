package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Demande de service de traiteur d'un résident : site, type de service, jour et heure (à l'heure du site), nombre de personnes (1 à
 * 500), lieu (≤ 120), restrictions alimentaires sans nommer personne (≤ 300) et remarques (≤ 500).
 */
public record DemandeTraiteurDemande(UUID siteId, UUID typeTraiteurId, LocalDate date, LocalTime heure, Integer personnes, String lieu,
                                     String restrictions, String remarques) {
}
