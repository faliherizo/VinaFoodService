package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/**
 * Modification d'un compte provisionné (SCIM {@code PATCH /Users/{id}}, ENF-08) : chaque champ nul reste inchangé ; {@code actif}
 * faux retire toute permission dès la requête suivante. Journalisée sous l'acteur SCIM.
 */
public record ModifierUtilisateurProvisionneCommande(LocataireId locataire, UtilisateurId utilisateur, Changements changements,
                                                     Acteur auteur) {

    /** Nouveau nom d'utilisateur, nom affiché, état ; {@code null} : inchangé. */
    public record Changements(String nomUtilisateur, String nomAffiche, Boolean actif) {
    }
}
