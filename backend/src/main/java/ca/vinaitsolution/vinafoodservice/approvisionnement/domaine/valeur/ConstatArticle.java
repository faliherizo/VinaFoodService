package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce que le chef constate au quai pour un article (EF-39 à EF-41) : la quantité livrée, le retour d'une non-conformité, la substitution
 * éventuelle, la date de péremption et le numéro de lot du fournisseur inscrits (transportés vers le lot d'inventaire, VF-12, VF-55).
 * On ne retourne pas plus que ce qui est livré, et une substitution refusée est rendue en entier.
 */
public record ConstatArticle(QuantiteRecue livree, Optional<Retour> retour, Optional<Substitution> substitution,
                             Optional<LocalDate> peremption, Optional<NumeroLotFournisseur> lot) {

    public static final String RETOUR_SUPERIEUR = "approvisionnement.reception.retour-superieur";
    public static final String SUBSTITUTION_A_RETOURNER = "approvisionnement.reception.substitution-a-retourner";

    public ConstatArticle {
        Objects.requireNonNull(livree, "livree");
        Objects.requireNonNull(retour, "retour");
        Objects.requireNonNull(substitution, "substitution");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(lot, "lot");
        if (retour.filter(rendu -> rendu.quantite().valeur().compareTo(livree.valeur()) > 0).isPresent()) {
            throw ValidationEchouee.surLeChamp("quantiteRetournee", RETOUR_SUPERIEUR);
        }
        if (substitution.filter(produit -> !produit.estAcceptee()).isPresent() && !estToutRetourne(livree, retour)) {
            throw ValidationEchouee.surLeChamp("quantiteRetournee", SUBSTITUTION_A_RETOURNER);
        }
    }

    private static boolean estToutRetourne(QuantiteRecue livree, Optional<Retour> retour) {
        return retour.filter(rendu -> rendu.quantite().valeur().compareTo(livree.valeur()) == 0).isPresent();
    }

    /** Quantité gardée (livrée − retournée), en unités de commande. */
    public BigDecimal acceptee() {
        return retour.map(rendu -> livree.moins(rendu.quantite())).orElse(livree.valeur());
    }

    public BigDecimal retournee() {
        return retour.map(rendu -> rendu.quantite().valeur()).orElse(BigDecimal.ZERO);
    }

    /** Prix par unité de commande de ce qui a été livré : celui de la substitution s'il est donné, sinon le prix convenu. */
    public BigDecimal prixEffectif(BigDecimal prixConvenu) {
        return substitution.flatMap(Substitution::prix).orElse(prixConvenu);
    }
}
