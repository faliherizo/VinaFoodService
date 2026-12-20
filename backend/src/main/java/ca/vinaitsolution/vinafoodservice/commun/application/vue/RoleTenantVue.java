package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Rôle du tenant (donnée du tenant, ADR 0005) : identifiant et nom, publié pour la désignation par rôle (VF-50). */
public record RoleTenantVue(UUID id, String nom) {

    public RoleTenantVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
    }
}
