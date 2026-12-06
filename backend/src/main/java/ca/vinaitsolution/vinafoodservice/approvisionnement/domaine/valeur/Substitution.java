package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Produit livré à la place de l'article commandé (EF-40, EF-41) : sa description (1 à {@value #DESCRIPTION_MAXIMUM} caractères), son
 * prix par unité de commande s'il diffère du prix convenu, et la décision du chef. Une substitution acceptée entre en inventaire comme
 * la denrée commandée ; refusée, elle devient un retour.
 */
public record Substitution(String description, Optional<BigDecimal> prix, boolean estAcceptee) {

    public static final int DESCRIPTION_MAXIMUM = 200;
    public static final String DESCRIPTION_INVALIDE = "approvisionnement.reception.substitution-invalide";
    public static final String PRIX_INVALIDE = "approvisionnement.reception.prix-invalide";
    private static final BigDecimal PRIX_MAXIMUM = new BigDecimal("999999");
    private static final int DECIMALES_PRIX = 4;

    public Substitution {
        Objects.requireNonNull(prix, "prix");
        if (description == null || description.isBlank() || description.strip().length() > DESCRIPTION_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("substitution.description", DESCRIPTION_INVALIDE);
        }
        if (prix.filter(Substitution::prixHorsBornes).isPresent()) {
            throw ValidationEchouee.surLeChamp("substitution.prix", PRIX_INVALIDE);
        }
        description = description.strip();
    }

    private static boolean prixHorsBornes(BigDecimal prix) {
        return prix.signum() <= 0 || prix.compareTo(PRIX_MAXIMUM) > 0 || prix.stripTrailingZeros().scale() > DECIMALES_PRIX;
    }
}
