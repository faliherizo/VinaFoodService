package ca.vinaitsolution.vinafoodservice.portabilite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.io.OutputStream;

/** Archive d'un export déjà consigné, écrite dans {@code sortie}. */
public record ProduireArchiveCommande(LocataireId locataire, OutputStream sortie) {
}
