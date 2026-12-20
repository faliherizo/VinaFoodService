package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Nombre de mes avis d'alertes non lus, pour l'en-tête de l'application (VF-56, ADR 0184). */
public record AvisNonLusRequete(LocataireId locataire, Acteur lecteur) {

    public AvisNonLusRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(lecteur, "lecteur");
    }
}
