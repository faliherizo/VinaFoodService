package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement;

import java.util.UUID;

/** Fournisseur d'identité retrouvé par son émetteur ou par le code du tenant ; {@code document} en JSON. */
public record FournisseurLocataireEnregistrement(UUID locataire, String code, String nom, String document) {
}
