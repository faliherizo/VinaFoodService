package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Groupe provisionné tel que le sert SCIM : nom, identifiant externe, membres (identifiants des comptes provisionnés). */
public record GroupeProvisionneVue(UUID id, String nom, Optional<String> identifiantExterne, List<UUID> membres) {

    public GroupeProvisionneVue {
        membres = List.copyOf(membres);
    }
}
