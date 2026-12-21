package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement;

import java.util.UUID;

/** Groupe provisionné et son nombre de membres. */
public record GroupeDenombreEnregistrement(UUID id, String nom, long membres) {
}
