package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;

import java.util.Objects;

/** Marque lu un avis de la personne authentifiée (VF-50). */
public record MarquerAvisLuCommande(LocataireId locataire, Acteur lecteur, AvisAlerteId avis) {

    public MarquerAvisLuCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(lecteur, "lecteur");
        Objects.requireNonNull(avis, "avis");
    }
}
