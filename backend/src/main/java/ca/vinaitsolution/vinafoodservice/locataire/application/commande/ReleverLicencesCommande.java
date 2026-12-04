package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Relever aujourd'hui (jour du tenant) les licences d'un tenant (ENF-16, ADR 0114) ; sans effet si le jour est déjà relevé. */
public record ReleverLicencesCommande(LocataireId locataire) {
}
