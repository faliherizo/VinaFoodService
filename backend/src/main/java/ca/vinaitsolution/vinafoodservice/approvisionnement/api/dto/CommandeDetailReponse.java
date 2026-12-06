package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Commande et ses lignes : en-tête, période des menus couverts, version (aussi en {@code ETag}), préparation, soumission, décision,
 * commentaire du dernier retour et moment de l'envoi (absents tant qu'ils n'ont pas eu lieu).
 */
public record CommandeDetailReponse(CommandeReponse commande, LocalDate du, LocalDate au, long version, ActeReponse preparation,
                                    ActeReponse soumission, ActeReponse decision, String commentaire, Instant envoyeeLe,
                                    List<LigneCommandeReponse> lignes) {

    /** Acte daté : sujet de la personne, instant. */
    public record ActeReponse(String par, Instant le) {
    }

    public CommandeDetailReponse {
        lignes = List.copyOf(lignes);
    }
}
