package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Factures d'une semaine à contrôler : un fournisseur ou tous, des sites (ceux de la portée) ou tous, et au plus {@code limite}
 * factures lues — la lecture en demande une de plus pour savoir qu'elle déborde, sans jamais tronquer en silence.
 */
public record FiltreFactures(SemaineIso semaine, Optional<FournisseurId> fournisseur, Optional<Set<SiteId>> sites, int limite) {

    public FiltreFactures {
        Objects.requireNonNull(semaine, "semaine");
        Objects.requireNonNull(fournisseur, "fournisseur");
        sites = sites.map(Set::copyOf);
        if (limite < 1) {
            throw new IllegalArgumentException("limite positive attendue");
        }
    }
}
