package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Set;

/**
 * Attributions de source {@code federation} (ENF-09, ADR 0111), pour tout le tenant : remplacées par l'union des rôles des groupes
 * provisionnés de la personne. Les attributions manuelles et celles de l'annuaire ne sont jamais touchées.
 */
public interface AttributionFederationRepository {

    /** Remplace les rôles donnés par la fédération à cet utilisateur ; rend les rôles retirés. */
    Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles);
}
