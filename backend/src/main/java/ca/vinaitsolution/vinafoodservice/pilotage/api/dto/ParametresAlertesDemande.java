package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Paramètres des alertes saisis : réglage de chaque type, niveaux critiques (500 au plus). */
public record ParametresAlertesDemande(List<ReglageAlerteDemande> reglages, List<NiveauCritiqueDemande> niveaux) {

    /** Type, activation, seuil. */
    public record ReglageAlerteDemande(String type, Boolean actif, Integer seuil) {
    }

    /** Denrée, site (nul : tous les sites), quantité dans l'unité principale de la denrée. */
    public record NiveauCritiqueDemande(UUID denreeId, UUID siteId, BigDecimal quantite) {
    }
}
