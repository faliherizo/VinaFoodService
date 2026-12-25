package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dernière soumission et décision (sujets et noms affichés des personnes, VF-90 ; un nom nul : plus de compte), commentaire général
 * d'un retour et commentaires par cellule (VF-90) ; nuls ou vides s'ils n'ont pas eu lieu.
 */
public record ValidationReponse(String soumisPar, String soumisParNom, Instant soumisLe, String decidePar, String decideParNom,
                                Instant decideLe, String commentaire, List<CommentaireCelluleReponse> commentaires) {

    /** Commentaire d'un repas d'un jour du cycle. */
    public record CommentaireCelluleReponse(int jour, UUID typeRepasId, String commentaire) {
    }
}
