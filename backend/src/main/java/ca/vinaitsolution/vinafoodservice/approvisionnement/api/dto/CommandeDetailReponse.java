package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Commande et ses lignes : en-tête, période des menus couverts, version (aussi en {@code ETag}), préparation, soumission, décision,
 * commentaire du dernier retour et moment de l'envoi (absents tant qu'ils n'ont pas eu lieu) ; ce qui suit l'envoi (VF-92) : numéro de
 * l'avenant courant, confirmation, annulation, échecs d'envoi par canal, historique des avenants du plus récent au plus ancien.
 */
public record CommandeDetailReponse(CommandeReponse commande, LocalDate du, LocalDate au, long version, ActeReponse preparation,
                                    ActeReponse soumission, ActeReponse decision, String commentaire, Instant envoyeeLe,
                                    List<LigneCommandeReponse> lignes, int avenant, ConfirmationReponse confirmation,
                                    AnnulationReponse annulation, List<EchecEnvoiReponse> echecsEnvoi, List<AvenantReponse> avenants) {

    /** Acte daté : sujet de la personne, instant. */
    public record ActeReponse(String par, Instant le) {
    }

    /** Confirmation du bon : origine ({@code INTERNE}, {@code FOURNISSEUR}), qui, quand. */
    public record ConfirmationReponse(String origine, String par, Instant le) {
    }

    /** Annulation : motif, qui, quand. */
    public record AnnulationReponse(String motif, String par, Instant le) {
    }

    /** Échec définitif de l'envoi par un canal ({@code COURRIEL}, {@code API}), daté. */
    public record EchecEnvoiReponse(String canal, Instant le) {
    }

    /** Avenant : numéro, motif, qui, quand, lignes changées. */
    public record AvenantReponse(int numero, String motif, String par, Instant le, List<ChangementReponse> lignes) {

        public AvenantReponse {
            lignes = List.copyOf(lignes);
        }
    }

    /** Quantité commandée d'une denrée avant et après l'avenant. */
    public record ChangementReponse(UUID denreeId, String denree, BigDecimal avant, BigDecimal apres) {
    }

    public CommandeDetailReponse {
        lignes = List.copyOf(lignes);
        echecsEnvoi = List.copyOf(echecsEnvoi);
        avenants = List.copyOf(avenants);
    }
}
