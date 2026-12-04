package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Lecture des paramètres de prévision du tenant (VF-16, CA-10). */
public record LireParametresPrevisionRequete(LocataireId locataire) {

    public LireParametresPrevisionRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
