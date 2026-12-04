package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.Set;

/**
 * Ce qu'une permission de la tarification ouvre à l'utilisateur (ADR 0139) : tout le tenant (donneur d'ordre), le seul fournisseur
 * auquel il est rattaché, ou les sites où la permission vaut (chef de site, prestataire). Aucun : la portée est refusée.
 */
public sealed interface PerimetreTarification {

    /** Nature publiée au client, qui adapte l'écran sans jamais décider de l'accès. */
    enum Nature { TENANT, FOURNISSEUR, SITES }

    Nature nature();

    default boolean estToutLeTenant() {
        return nature() == Nature.TENANT;
    }

    /** Permission valant pour tout le tenant. */
    record ToutLeTenant() implements PerimetreTarification {

        @Override
        public Nature nature() {
            return Nature.TENANT;
        }
    }

    /** Utilisateur rattaché à ce fournisseur : ses listes de prix seulement. */
    record DuFournisseur(FournisseurId fournisseur) implements PerimetreTarification {

        public DuFournisseur {
            Objects.requireNonNull(fournisseur, "fournisseur");
        }

        @Override
        public Nature nature() {
            return Nature.FOURNISSEUR;
        }
    }

    /** Permission valant sur ces sites (au moins un) : les prix et contrats qui les concernent. */
    record DesSites(Set<SiteId> sites) implements PerimetreTarification {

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
    }
}
