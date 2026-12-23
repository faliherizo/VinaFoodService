package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Prévisionnel hebdomadaire saisi par le prestataire pour un site (EF-52) : il remplace le coût prévu calculé de cette semaine. De 0 à
 * 10 000 000 $, au cent ; chaque saisie s'ajoute au journal, la plus récente fait foi. Elle porte le prestataire de la personne qui
 * l'a écrite (ADR 0195), vide pour le donneur d'ordre : chaque prestataire ne relit que ses saisies.
 */
public record PrevisionnelSaisi(SiteId site, SemaineIso semaine, BigDecimal montant, Acte par, Optional<PrestataireId> prestataire) {

    public static final String MONTANT_INVALIDE = "finance.previsionnel.montant-invalide";
    private static final BigDecimal MAXIMUM = new BigDecimal("10000000");

    public PrevisionnelSaisi {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(semaine, "semaine");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(prestataire, "prestataire");
        montant = exiger(Optional.ofNullable(montant));
    }

    /** @throws ValidationEchouee sur {@code montant} absent, négatif, au-delà de 10 000 000 $ ou du cent */
    public static BigDecimal exiger(Optional<BigDecimal> montant) {
        return montant.filter(valeur -> valeur.signum() >= 0 && valeur.compareTo(MAXIMUM) <= 0
                        && valeur.stripTrailingZeros().scale() <= Valorisation.DECIMALES_MONTANT)
                .map(valeur -> valeur.setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.UNNECESSARY))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("montant", MONTANT_INVALIDE));
    }
}
