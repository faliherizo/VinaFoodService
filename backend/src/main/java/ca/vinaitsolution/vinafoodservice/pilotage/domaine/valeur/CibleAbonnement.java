package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Cible d'un abonnement (VF-50) : un type d'alerte, à un site ou à tous les sites que l'abonné lit (site absent). */
public record CibleAbonnement(Optional<UUID> site, TypeAlerte type) {

    public CibleAbonnement {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(type, "type");
    }

    public boolean estTousLesSites() {
        return site.isEmpty();
    }

    /** L'alerte est-elle de ce type et, si la cible nomme un site, de ce site ? */
    public boolean couvre(Alerte alerte) {
        return alerte.type() == type && site.map(alerte.siteId()::equals).orElse(true);
    }
}
