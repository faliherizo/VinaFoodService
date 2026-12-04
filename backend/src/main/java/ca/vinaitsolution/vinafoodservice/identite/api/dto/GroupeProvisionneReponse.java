package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;
import java.util.UUID;

/** Groupe provisionné vu par l'administration : nom, nombre de membres, rôles liés. */
public record GroupeProvisionneReponse(UUID id, String nom, long nombreMembres, List<UUID> roleIds) {

    public GroupeProvisionneReponse {
        roleIds = List.copyOf(roleIds);
    }
}
