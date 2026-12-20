package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.List;

/** Abonnements par rôle du tenant et sites qu'une cible peut nommer (VF-50). */
public record AbonnementsRolesVue(List<RoleAbonneVue> roles, List<SitePilotageVue> sites) {

    public AbonnementsRolesVue {
        roles = List.copyOf(roles);
        sites = List.copyOf(sites);
    }
}
