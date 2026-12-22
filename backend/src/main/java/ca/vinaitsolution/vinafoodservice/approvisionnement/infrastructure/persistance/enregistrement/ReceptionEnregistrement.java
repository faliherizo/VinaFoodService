package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;

import java.util.UUID;

/** En-tête d'une réception, avec le numéro, le site et le fournisseur de sa commande (une jointure, sans association). */
public record ReceptionEnregistrement(ReceptionJpa reception, String numero, UUID siteId, UUID fournisseurId) {
}
