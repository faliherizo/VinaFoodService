package ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Un tenant vient d'être inscrit au registre (MT-01) : les modules préparent ses données initiales dans la même transaction. */
public record LocataireInscrit(LocataireId locataire) implements EvenementDomaine {
}
