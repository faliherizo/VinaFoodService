package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Seuil de double contrôle des demandes de crédit ou de charge, donnée du tenant (ADR 0005, ADR 0147) : au-delà, la demande est émise
 * par une autre personne que celle qui l'a préparée. Sans seuil, la personne qui prépare peut émettre.
 */
public record SeuilDoubleControle(Optional<BigDecimal> montant) {

    public static final String INVALIDE = "finance.controle.seuil-invalide";
    static final BigDecimal MAXIMUM = new BigDecimal("10000000");
    public static final SeuilDoubleControle AUCUN = new SeuilDoubleControle(Optional.empty());

    /** @throws ValidationEchouee sur {@code seuilDoubleControle} hors de 0 à 10 000 000 $ ou au-delà du cent */
    public SeuilDoubleControle {
        Objects.requireNonNull(montant, "montant");
        if (montant.filter(valeur -> valeur.signum() < 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > Valorisation.DECIMALES_MONTANT).isPresent()) {
            throw ValidationEchouee.surLeChamp("seuilDoubleControle", INVALIDE);
        }
    }

    public boolean estDepassePar(BigDecimal valeur) {
        return montant.filter(seuil -> valeur.compareTo(seuil) > 0).isPresent();
    }
}
