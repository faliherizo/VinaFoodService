package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Repas visé (jour du cycle, type de repas), ses choix dans l'ordre servi (vide ou absent : le repas est effacé), la variante servie
 * de ses mets (absente : chaque mets selon sa composition prévue ; VF-89) et motif facultatif.
 */
public record RepasDemande(int jour, UUID typeRepasId, List<UUID> choix, List<VarianteServieDemande> variantes, String motif) {
}
