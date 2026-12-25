package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Retour du cycle par la gestion de contrats : commentaire général (1 à 2 000 caractères) et commentaires par cellule (VF-90, au plus
 * 100) ; au moins l'un des deux.
 */
public record RetourDemande(String commentaire, List<CommentaireCellule> commentaires) {

    /** Commentaire d'un repas (jour du cycle, type de repas), 1 à 2 000 caractères. */
    public record CommentaireCellule(Integer jour, UUID typeRepasId, String commentaire) {
    }
}
