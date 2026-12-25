package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Repas composé d'un jour du cycle : ses mets dans l'ordre servi, les variantes servies (VF-89) et les mets placés par une
 * recommandation acceptée (VF-90 : s'en écarter exige un motif).
 */
public record RepasReponse(int jour, UUID typeRepasId, List<MetsServiReponse> choix, List<VarianteServieReponse> variantes,
                           List<UUID> recommandes) {
}
