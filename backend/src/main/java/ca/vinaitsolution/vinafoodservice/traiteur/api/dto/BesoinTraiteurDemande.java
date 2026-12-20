package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Modification d'une demande par le résident : mêmes champs que le dépôt, sans le site (fixé au dépôt) ; sans adresse d'avis,
 * l'adresse donnée auparavant est retirée (ADR 0171).
 */
public record BesoinTraiteurDemande(UUID typeTraiteurId, LocalDate date, LocalTime heure, Integer personnes, String lieu,
                                    String restrictions, String remarques, String courrielAvis, Boolean consentementAvis) {
}
