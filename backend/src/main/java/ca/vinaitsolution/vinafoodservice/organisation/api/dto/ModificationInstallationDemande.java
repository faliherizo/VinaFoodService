package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.UUID;

/**
 * Nouveau réglage d'un site (VF-01d) : remplacement complet ; {@code regionId} et {@code capacite} absents (null) les retirent.
 * Le code, le type et la période ne se modifient pas.
 */
public record ModificationInstallationDemande(String nom, String fuseau, UUID regionId, Integer capacite) {
}
