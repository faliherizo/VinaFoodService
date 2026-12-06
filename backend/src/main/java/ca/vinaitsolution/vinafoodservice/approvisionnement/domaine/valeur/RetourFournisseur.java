package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Ligne d'une demande de remboursement (EF-40) : la denrée rendue, son motif, la quantité en unités de commande et le prix du livré.
 * Rien n'est remplacé : la prochaine livraison est dans deux semaines.
 */
public record RetourFournisseur(DenreeId denree, String nom, Retour retour, BigDecimal prix) {

    public RetourFournisseur {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(retour, "retour");
        Objects.requireNonNull(prix, "prix");
    }

    /** Quantité retournée × prix, au cent. */
    public BigDecimal montant() {
        return retour.quantite().valeur().multiply(prix).setScale(2, RoundingMode.HALF_UP);
    }
}
