package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;

/**
 * Ce dont on compte les demandes (API4:2023) : le couple (origine réseau, identifiant) pour une demande qui vise un compte, l'origine
 * seule pour les autres, l'organisation, les liens émis pour un compte, ou les ressaisies d'une personne connectée. Chaque portée a son propre quota, réglé par l'exploitation.
 * Le couple évite de bloquer tout un établissement qui sort par une seule adresse (NAT) quand une personne s'acharne.
 */
public record CleDebit(Portee portee, String valeur) {

    /** Portées comptées séparément. */
    public enum Portee {
        ORIGINE,
        ORIGINE_IDENTIFIANT,
        ORGANISATION,
        LIENS_DU_COMPTE,
        /** Ressaisies du mot de passe d'une personne connectée (enrôlement, signature ; VM-06b). */
        REAUTHENTIFICATION,
        /** Requêtes du client SCIM d'un tenant (ADR 0111) : ses adresses sont partagées, seul le tenant les distingue. */
        SCIM_TENANT
    }

    public CleDebit {
        Objects.requireNonNull(portee, "portee");
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("clé de débit vide");
        }
    }

    @Override
    public String toString() {
        return "CleDebit[" + portee + "]";
    }
}
