package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/** Prévision des présences d'un site sur une période de 1 à 31 jours (VF-16, CA-5). */
public record PrevoirPresencesRequete(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {

    public PrevoirPresencesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
