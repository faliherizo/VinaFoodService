package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;

/** La plage n'est plus interne : le second facteur y sera exigé. Journalisée (MT-05). */
public record RetirerPlageCommande(LocataireId locataire, PlageReseauId id) {
}
