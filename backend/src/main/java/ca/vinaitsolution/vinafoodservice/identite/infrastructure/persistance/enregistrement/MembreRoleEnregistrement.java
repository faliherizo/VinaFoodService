package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement;

import java.util.UUID;

/** Sujet d'une personne active à qui un rôle est attribué. */
public record MembreRoleEnregistrement(UUID roleId, String sujet) {
}
