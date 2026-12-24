package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Produit livré à la place de l'article commandé (EF-40, EF-41) : sa description (1 à {@value #DESCRIPTION_MAXIMUM} caractères), son
 * prix par unité de commande s'il diffère du prix convenu, la décision du chef et, s'il est choisi chez le fournisseur, l'article
 * d'une autre denrée (VF-91). Une substitution décrite seulement entre en inventaire comme la denrée commandée ; avec un produit
 * substitué, elle entre sous la denrée de ce produit. Refusée, elle devient un retour. Sans description, celle d'un produit
 * substitué est « nom — format ».
 */
public record Substitution(String description, Optional<BigDecimal> prix, boolean estAcceptee, Optional<ProduitSubstitue> produit) {

    public static final int DESCRIPTION_MAXIMUM = 200;
    public static final String DESCRIPTION_INVALIDE = "approvisionnement.reception.substitution-invalide";
    public static final String PRIX_INVALIDE = "approvisionnement.reception.prix-invalide";
    private static final BigDecimal PRIX_MAXIMUM = new BigDecimal("999999");
    private static final int DECIMALES_PRIX = 4;

    public Substitution {
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(produit, "produit");
        if ((description == null || description.isBlank()) && produit.isPresent()) {
            description = tronquee(produit.get().description());
        }
        if (description == null || description.isBlank() || description.strip().length() > DESCRIPTION_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("substitution.description", DESCRIPTION_INVALIDE);
        }
        if (prix.filter(Substitution::prixHorsBornes).isPresent()) {
            throw ValidationEchouee.surLeChamp("substitution.prix", PRIX_INVALIDE);
        }
        description = description.strip();
    }

    /** Substitution décrite seulement (VF-10). */
    public Substitution(String description, Optional<BigDecimal> prix, boolean estAcceptee) {
        this(description, prix, estAcceptee, Optional.empty());
    }

    private static String tronquee(String texte) {
        return texte.length() > DESCRIPTION_MAXIMUM ? texte.substring(0, DESCRIPTION_MAXIMUM) : texte;
    }

    /** Prix effectif par unité de commande : le prix saisi, à défaut celui du produit substitué, à défaut le prix convenu commandé. */
    public BigDecimal prixEffectif(BigDecimal prixConvenu) {
        return prix.or(() -> produit.map(ProduitSubstitue::prixConvenu)).orElse(prixConvenu);
    }

    private static boolean prixHorsBornes(BigDecimal prix) {
        return prix.signum() <= 0 || prix.compareTo(PRIX_MAXIMUM) > 0 || prix.stripTrailingZeros().scale() > DECIMALES_PRIX;
    }
}
