package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Paramètres de la synchronisation du tenant (VF-40). */
public record LireParametresSynchronisationRequete(LocataireId locataire) {

    public LireParametresSynchronisationRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
