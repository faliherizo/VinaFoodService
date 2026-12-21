package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Canal de mes avis d'alertes (VF-59). */
public record MonCanalAvisRequete(LocataireId locataire, Acteur personne) {

    public MonCanalAvisRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(personne, "personne");
    }
}
