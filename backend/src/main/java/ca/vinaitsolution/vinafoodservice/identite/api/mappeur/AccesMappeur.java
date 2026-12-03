package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.AttributionReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.RoleReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.UtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;

/** Vues → réponses de l'administration des accès (MT-07). */
public final class AccesMappeur {

    private AccesMappeur() {
    }

    public static RoleReponse role(RoleVue vue) {
        return new RoleReponse(vue.id(), vue.code(), vue.nom(), vue.permissions().stream().sorted().toList());
    }

    public static UtilisateurReponse utilisateur(UtilisateurVue vue) {
        return new UtilisateurReponse(vue.id(), vue.sujet(), vue.nomAffiche(), vue.estActif());
    }

    public static AttributionReponse attribution(AttributionVue vue) {
        return new AttributionReponse(vue.id(), vue.roleId(), vue.codeRole(), vue.installationId().orElse(null));
    }

    public static PageReponse<UtilisateurReponse> utilisateurs(Page<UtilisateurVue> page) {
        return new PageReponse<>(page.elements().stream().map(AccesMappeur::utilisateur).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }
}
