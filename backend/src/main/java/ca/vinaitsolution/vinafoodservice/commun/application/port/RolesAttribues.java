package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié (VF-50, module identite) : rôles du tenant et sujets des comptes <strong>actifs</strong> auxquels ils sont attribués,
 * quelle qu'en soit la portée d'installation. Un rôle inconnu ou d'un autre tenant n'a aucun membre.
 */
public interface RolesAttribues {

    /** Membres lus au plus par lecture, tous rôles confondus. */
    int MEMBRES_MAX = 5_000;

    /** Rôles du tenant, par nom. */
    @ReferentielBorne
    List<RoleTenantVue> roles(LocataireId locataire);

    /** Sujets des comptes actifs de chaque rôle demandé ; un rôle sans membre est absent. */
    Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> roles);

    /**
     * Rôles attribués à la personne si son compte est actif (VF-52 : composition du tableau de bord de son profil) ; aucun pour un
     * compte inconnu, désactivé ou d'un autre tenant.
     */
    Set<UUID> rolesDe(LocataireId locataire, Acteur acteur);
}
