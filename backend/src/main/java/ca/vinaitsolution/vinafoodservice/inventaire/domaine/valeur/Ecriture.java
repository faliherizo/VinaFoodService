package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Objects;

/** Où, par qui et quand un mouvement est écrit. */
public record Ecriture(LocataireId locataire, SiteId site, Acteur auteur, Instant le) {

    public Ecriture {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
