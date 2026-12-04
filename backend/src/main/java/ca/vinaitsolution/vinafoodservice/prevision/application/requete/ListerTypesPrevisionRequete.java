package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Lecture des types désignés pour la prévision (VF-16). */
public record ListerTypesPrevisionRequete(LocataireId locataire) {

    public ListerTypesPrevisionRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
