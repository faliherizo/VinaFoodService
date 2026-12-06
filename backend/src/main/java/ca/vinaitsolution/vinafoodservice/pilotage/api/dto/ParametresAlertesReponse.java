package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Paramètres des alertes du tenant et leur version (ETag). */
public record ParametresAlertesReponse(List<ReglageAlerteReponse> reglages, List<NiveauCritiqueReponse> niveaux, long version) {

    /** Réglage d'un type : activation, seuil, unité et bornes du seuil. */
    public record ReglageAlerteReponse(String type, boolean actif, int seuil, String unite, int minimum, int maximum, int parDefaut) {
    }

    /** Niveau critique : denrée (nom et unité principale, nuls si elle a disparu du catalogue), site (nul : tous), quantité. */
    public record NiveauCritiqueReponse(UUID denreeId, String nomDenree, UUID unitePrincipaleId, UUID siteId, BigDecimal quantite) {
    }
}
