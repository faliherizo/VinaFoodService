package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;

/** Le groupe ne donnera plus ce rôle (effet à la connexion suivante). Journalisée (MT-05). */
public record RetirerCorrespondanceCommande(LocataireId locataire, CorrespondanceGroupeId id) {
}
