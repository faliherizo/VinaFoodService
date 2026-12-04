package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.List;
import java.util.UUID;

/** Groupe provisionné vu par l'administration du tenant : nom, nombre de membres, rôles liés. */
public record GroupeRolesVue(UUID id, String nom, long nombreMembres, List<UUID> roleIds) {

    public GroupeRolesVue {
        roleIds = List.copyOf(roleIds);
    }
}
