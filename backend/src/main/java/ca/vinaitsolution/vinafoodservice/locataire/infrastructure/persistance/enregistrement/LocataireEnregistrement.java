package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.ProfilLocataireJpa;

import java.util.UUID;

/** Tenant tel que lu au registre ; motif nul : tenant actif. */
public record LocataireEnregistrement(UUID id, ProfilLocataireJpa profil, String administrateurInitial, String motifSuspension) {
}
