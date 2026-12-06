package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Seuil d'approbation des transferts, donnée du tenant (ADR 0005) : un transfert dont la valeur le dépasse attend l'approbation
 * d'une autre personne (maquette 19, annotation 1). Sans seuil, aucun transfert n'en attend.
 */
public record SeuilApprobation(Optional<BigDecimal> montant) {

    public static final SeuilApprobation AUCUN = new SeuilApprobation(Optional.empty());
    public static final String SEUIL_INVALIDE = "finance.parametres.seuil-invalide";
    static final BigDecimal MAXIMUM = new BigDecimal("10000000");

    /** @throws ValidationEchouee sur {@code seuilApprobation} hors de 0 à 10 000 000 $ ou au-delà du cent */
    public SeuilApprobation {
        Objects.requireNonNull(montant, "montant");
        if (montant.filter(valeur -> valeur.signum() < 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > Valorisation.DECIMALES_MONTANT).isPresent()) {
            throw ValidationEchouee.surLeChamp("seuilApprobation", SEUIL_INVALIDE);
        }
    }

    public boolean estDepassePar(BigDecimal valeur) {
        return montant.filter(seuil -> valeur.compareTo(seuil) > 0).isPresent();
    }
}
