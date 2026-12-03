package ca.vinaitsolution.vinafoodservice.retention.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Contenu d'un document de l'archive du tenant. */
public record ConsulterArchiveRequete(LocataireId locataire, UUID document) {
}
