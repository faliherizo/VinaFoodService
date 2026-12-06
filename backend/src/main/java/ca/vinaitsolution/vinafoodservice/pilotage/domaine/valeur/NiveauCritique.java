package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Niveau critique d'une denrée (EF-47, VF-11) : quantité, dans l'unité principale de la denrée (celle du stock théorique, ADR
 * 0103), sous laquelle son stock est critique — pour un site, ou pour tous les sites du tenant si aucun n'est nommé.
 */
public record NiveauCritique(UUID denree, Optional<UUID> site, BigDecimal quantite) {

    public static final String QUANTITE_INVALIDE = "pilotage.alertes.quantite-invalide";
    static final BigDecimal MAXIMUM = new BigDecimal("1000000");
    static final int DECIMALES = 3;

    /** @throws ValidationEchouee si la quantité est négative, dépasse un million ou porte plus de trois décimales */
    public NiveauCritique {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(quantite, "quantite");
        if (quantite.signum() < 0 || quantite.compareTo(MAXIMUM) > 0 || quantite.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("quantite", QUANTITE_INVALIDE);
        }
    }

    /** Le niveau vaut-il pour ce site ? Un niveau sans site vaut pour tous. */
    public boolean vautPour(UUID autreSite) {
        return site.map(autreSite::equals).orElse(true);
    }
}
