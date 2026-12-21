package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

/**
 * Factures datées d'une période, bornes incluses, aux sites donnés (VF-60 : rapprochement des prix facturés pour les contrôles de
 * cohérence) ; au plus {@code limite} factures lues — la lecture en demande une de plus pour savoir qu'elle déborde, sans jamais
 * tronquer en silence. Aucun site : aucune facture.
 */
public record FiltrePeriodeFactures(LocalDate du, LocalDate au, Set<SiteId> sites, int limite) {

    public FiltrePeriodeFactures {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        sites = Set.copyOf(sites);
        if (au.isBefore(du)) {
            throw new IllegalArgumentException("période inversée : " + du + " après " + au);
        }
        if (limite < 1) {
            throw new IllegalArgumentException("limite positive attendue");
        }
    }

    /** La facture datée de ce jour, à ce site, est-elle retenue ? */
    public boolean retient(LocalDate date, SiteId site) {
        return !date.isBefore(du) && !date.isAfter(au) && sites.contains(site);
    }
}
