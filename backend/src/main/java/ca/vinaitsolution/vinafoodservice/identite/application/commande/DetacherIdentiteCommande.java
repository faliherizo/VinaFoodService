package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

public record DetacherIdentiteCommande(LocataireId locataire, UtilisateurId utilisateur, IdentiteExterneId identite) {
}
