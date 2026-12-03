package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Tenant tel qu'il figure sur une préfacture : identifiant, code et nom à la date du calcul (pièce conservée, ADR 0021). */
public record TenantFacture(UUID id, String code, String nom) {

    public TenantFacture {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
