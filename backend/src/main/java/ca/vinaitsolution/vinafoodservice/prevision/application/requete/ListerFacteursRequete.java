package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/** Facteurs d'un site qui chevauchent une période (VF-16, CA-4). */
public record ListerFacteursRequete(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {

    public ListerFacteursRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
