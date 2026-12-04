package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Nouveau cycle de menus d'un site : nom, durée en jours, premier jour. */
public record NouveauCycleDemande(UUID siteId, String nom, Integer dureeJours, LocalDate debut) {
}
