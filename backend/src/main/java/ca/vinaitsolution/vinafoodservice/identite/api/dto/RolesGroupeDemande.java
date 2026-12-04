package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;
import java.util.UUID;

/** Rôles du tenant liés au groupe provisionné ; une liste vide délie tout. */
public record RolesGroupeDemande(List<UUID> roleIds) {
}
