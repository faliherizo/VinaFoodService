package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Une facture fournisseur a été saisie (EF-43, EF-51 ; ADR 0160) : son montant devient le compte à payer de la commande qu'elle règle,
 * et l'engagement de cette commande est levé. Imputée hors de la transaction de la saisie. Types neutres (JDK et commun).
 */
public record FactureSaisie(LocataireId locataire, UUID facture, UUID commande, Piece piece) implements EvenementDomaine {

    /** Numéro et date de la facture. */
    public record Piece(String numero, LocalDate date) {

        public Piece {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(date, "date");
        }
    }

    public FactureSaisie {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(facture, "facture");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(piece, "piece");
    }
}
