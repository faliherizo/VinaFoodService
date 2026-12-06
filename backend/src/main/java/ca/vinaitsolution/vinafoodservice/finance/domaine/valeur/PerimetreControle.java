package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.Set;

/**
 * Ce qu'une permission du contrôle des prix ouvre à l'utilisateur (ADR 0101, 0139) : tout le tenant (donneur d'ordre), le seul
 * fournisseur auquel il est rattaché (ses factures et ses demandes émises), ou les sites où la permission vaut (prestataire).
 */
public sealed interface PerimetreControle {

    /** Nature publiée au client, qui adapte l'écran sans jamais décider de l'accès. */
    enum Nature { TENANT, FOURNISSEUR, SITES }

    Nature nature();

    /** Le perimètre couvre-t-il une facture de ce fournisseur à ce site ? */
    boolean couvre(FournisseurId fournisseur, SiteId site);

    /** Permission valant pour tout le tenant. */
    record ToutLeTenant() implements PerimetreControle {

        @Override
        public Nature nature() {
            return Nature.TENANT;
        }

        @Override
        public boolean couvre(FournisseurId fournisseur, SiteId site) {
            return true;
        }
    }

    /** Utilisateur rattaché à ce fournisseur : ses factures et ses demandes. */
    record DuFournisseur(FournisseurId fournisseur) implements PerimetreControle {

        public DuFournisseur {
            Objects.requireNonNull(fournisseur, "fournisseur");
        }

        @Override
        public Nature nature() {
            return Nature.FOURNISSEUR;
        }

        @Override
        public boolean couvre(FournisseurId autre, SiteId site) {
            return fournisseur.equals(autre);
        }
    }

    /** Permission valant sur ces sites (au moins un). */
    record DesSites(Set<SiteId> sites) implements PerimetreControle {

        public DesSites {
            sites = Set.copyOf(sites);
            if (sites.isEmpty()) {
                throw new IllegalArgumentException("Un périmètre de sites compte au moins un site");
            }
        }

        @Override
        public Nature nature() {
            return Nature.SITES;
        }

        @Override
        public boolean couvre(FournisseurId fournisseur, SiteId site) {
            return sites.contains(site);
        }
    }
}
