package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Règle saisie ; une liste absente est vide, les paramètres que la stratégie n'admet pas sont ignorés ; {@code typeSiteId} : portée
 * de la règle (VF-90 ; nul : tous les sites).
 */
public record RegleDemande(String strategie, Parametres parametres, String severite, boolean estActive, UUID typeSiteId) {

    /** Paramètres saisis. */
    public record Parametres(List<UUID> familles, List<AccordDemande> accords, Integer seuil, List<UUID> typesRepas,
                             List<UUID> typesPlat) {
    }
}
