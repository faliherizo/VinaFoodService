package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Sites dont la personne peut télécharger les données sur la tablette (VF-15). */
public record ListerSitesSynchronisationRequete(LocataireId locataire) {

    public ListerSitesSynchronisationRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
