package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Remplacement d'un repas (EF-27) : choix avant et après, variantes servies avant et après (VF-89), motif (nul s'il n'a pas été donné),
 * sujet de l'auteur, instant.
 */
public record ModificationMenuReponse(int jour, UUID typeRepasId, List<UUID> avant, List<UUID> apres,
                                      List<VarianteServieReponse> variantesAvant, List<VarianteServieReponse> variantesApres, String motif,
                                      String auteur, Instant le) {
}
