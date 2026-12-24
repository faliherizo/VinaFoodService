package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce que le chef constate au quai pour un article (EF-39 à EF-41) : la quantité livrée, le retour d'une non-conformité, la substitution
 * éventuelle, la date de péremption et le numéro de lot du fournisseur inscrits (transportés vers le lot d'inventaire, VF-12, VF-55) et
 * le lieu de stockage où le lot est rangé (VF-91). On ne retourne pas plus que ce qui est livré, une substitution refusée est rendue en
 * entier, et un lieu range un lot : il exige une péremption ou un numéro de lot (ADR 0132).
 */
public record ConstatArticle(QuantiteRecue livree, Optional<Retour> retour, Optional<Substitution> substitution,
                             Optional<LocalDate> peremption, Optional<NumeroLotFournisseur> lot, Optional<LieuStockageId> lieu) {

    public static final String RETOUR_SUPERIEUR = "approvisionnement.reception.retour-superieur";
    public static final String SUBSTITUTION_A_RETOURNER = "approvisionnement.reception.substitution-a-retourner";
    public static final String LIEU_SANS_LOT = "approvisionnement.reception.lieu-sans-lot";
    public static final String CHAMP_LIEU = "lieuStockageId";

    public ConstatArticle {
        Objects.requireNonNull(livree, "livree");
        Objects.requireNonNull(retour, "retour");
        Objects.requireNonNull(substitution, "substitution");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(lieu, "lieu");
        if (retour.filter(rendu -> rendu.quantite().valeur().compareTo(livree.valeur()) > 0).isPresent()) {
            throw ValidationEchouee.surLeChamp("quantiteRetournee", RETOUR_SUPERIEUR);
        }
        if (substitution.filter(produit -> !produit.estAcceptee()).isPresent() && !estToutRetourne(livree, retour)) {
            throw ValidationEchouee.surLeChamp("quantiteRetournee", SUBSTITUTION_A_RETOURNER);
        }
        if (lieu.isPresent() && peremption.isEmpty() && lot.isEmpty()) {
            throw ValidationEchouee.surLeChamp(CHAMP_LIEU, LIEU_SANS_LOT);
        }
    }

    /** Constat sans lieu de stockage (VF-10, VF-55). */
    public ConstatArticle(QuantiteRecue livree, Optional<Retour> retour, Optional<Substitution> substitution, Optional<LocalDate> peremption,
                          Optional<NumeroLotFournisseur> lot) {
        this(livree, retour, substitution, peremption, lot, Optional.empty());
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

    /** Prix par unité de commande de ce qui a été livré : celui de la substitution (saisi, sinon du produit substitué), sinon le prix convenu. */
    public BigDecimal prixEffectif(BigDecimal prixConvenu) {
        return substitution.map(produit -> produit.prixEffectif(prixConvenu)).orElse(prixConvenu);
    }

    /** Produit d'une autre denrée livré à la place et accepté : il entre en inventaire sous sa propre identité. */
    public Optional<ProduitSubstitue> substitutGarde() {
        return substitution.filter(Substitution::estAcceptee).flatMap(Substitution::produit);
    }
}
