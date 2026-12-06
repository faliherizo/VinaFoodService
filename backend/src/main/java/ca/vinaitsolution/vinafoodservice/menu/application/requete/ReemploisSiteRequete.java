package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/** Réemploi des surplus utilisables d'un site un jour (EF-48, registre des surplus). */
public record ReemploisSiteRequete(LocataireId locataire, SiteId site, LocalDate jour) {

    public ReemploisSiteRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
    }
}
