package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/**
 * Permissions de l'utilisateur de ce sujet dans le tenant, pour la requête en cours, selon son appartenance en vigueur ce jour
 * (jour civil de l'horloge de la plateforme, ADR 0201).
 */
public record ResoudrePermissionsRequete(LocataireId locataire, String sujet, LocalDate jour) {
}
