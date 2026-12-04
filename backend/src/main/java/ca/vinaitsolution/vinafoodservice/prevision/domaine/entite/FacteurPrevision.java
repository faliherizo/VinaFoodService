package ca.vinaitsolution.vinafoodservice.prevision.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.DescriptionFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EffetPourcentage;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PeriodeFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeFacteurId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Facteur déclaré sur un site pour une période (VF-16, CA-3) : des travaux ou un événement hors norme, dont l'effet sur la
 * fréquentation est estimé en pourcentage. Il ne se modifie pas : il se retire et se déclare de nouveau.
 */
public record FacteurPrevision(FacteurId id, LocataireId locataire, Portee portee, Nature nature, EffetPourcentage effet,
                               DescriptionFacteur description) {

    /** Où et quand il s'applique. */
    public record Portee(SiteId site, PeriodeFacteur periode) {

        public Portee {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(periode, "periode");
        }
    }

    /** Sa nature et son type, choisi dans le catalogue que le tenant a désigné pour cette nature. */
    public record Nature(NatureFacteur nature, TypeFacteurId type) {

        public Nature {
            Objects.requireNonNull(nature, "nature");
            Objects.requireNonNull(type, "type");
        }
    }

    public FacteurPrevision {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(effet, "effet");
        Objects.requireNonNull(description, "description");
    }

    public SiteId site() {
        return portee.site();
    }

    public boolean couvre(LocalDate jour) {
        return portee.periode().couvre(jour);
    }
}
