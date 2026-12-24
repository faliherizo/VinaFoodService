package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.List;
import java.util.Optional;

/** Projections des accès du tenant. */
public interface AccesLecture {

    @ReferentielBorne
    List<RoleVue> roles(LocataireId locataire);

    Page<UtilisateurVue> utilisateurs(LocataireId locataire, Pagination pagination);

    Optional<UtilisateurVue> utilisateur(LocataireId locataire, UtilisateurId id);

    @ReferentielBorne
    List<AttributionVue> attributions(LocataireId locataire, UtilisateurId utilisateur);

    /** Permissions des rôles de l'utilisateur actif de ce sujet, rattachement non résolu ; vide s'il est inconnu ou désactivé. */
    Optional<PermissionsEffectivesVue> permissionsDe(LocataireId locataire, String sujet);
}
