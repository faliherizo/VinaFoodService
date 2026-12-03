package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Set;

/**
 * Attributions données par l'annuaire (source {@code annuaire}, EF-31), pour tout le tenant : remplacées à chaque connexion par les
 * rôles des groupes présents. Les attributions manuelles ne sont jamais touchées.
 */
public interface AttributionAnnuaireRepository {

    /** Remplace les rôles donnés par l'annuaire à cet utilisateur ; rend les rôles retirés. */
    Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles);
}
