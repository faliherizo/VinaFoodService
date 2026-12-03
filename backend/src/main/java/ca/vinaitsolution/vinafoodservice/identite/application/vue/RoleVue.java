package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.Set;
import java.util.UUID;

public record RoleVue(UUID id, String code, String nom, Set<String> permissions) {

    public RoleVue {
        permissions = Set.copyOf(permissions);
    }
}
