package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Remplacement d'un repas (EF-27) : choix avant et après, variantes servies avant et après (VF-89), mets recommandés écartés (VF-90),
 * motif (nul s'il n'a pas été donné), sujet et nom affiché de l'auteur (VF-90 ; nom nul : plus de compte), instant.
 */
public record ModificationMenuReponse(int jour, UUID typeRepasId, List<UUID> avant, List<UUID> apres,
                                      List<VarianteServieReponse> variantesAvant, List<VarianteServieReponse> variantesApres,
                                      List<UUID> recommandesEcartes, String motif, String auteur, String auteurNom, Instant le) {
}
