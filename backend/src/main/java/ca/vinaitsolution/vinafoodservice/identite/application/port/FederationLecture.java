package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;

import java.util.Optional;

/** Ce que l'administration du tenant lit de sa fédération : jeton SCIM, groupes provisionnés et leurs rôles, protection (ADR 0111). */
public interface FederationLecture {

    Optional<EtatJetonScimVue> jeton(LocataireId locataire);

    Page<GroupeRolesVue> groupes(LocataireId locataire, Pagination pagination);

    Optional<ProtectionAdministrationVue> protection(LocataireId locataire);
}
