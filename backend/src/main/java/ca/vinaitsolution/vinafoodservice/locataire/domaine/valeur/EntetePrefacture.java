package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Ce qui désigne une préfacture : identifiant, période et tenant facturé. */
public record EntetePrefacture(PrefactureId id, Periode periode, TenantFacture tenant) {

    public EntetePrefacture {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(tenant, "tenant");
    }
}
