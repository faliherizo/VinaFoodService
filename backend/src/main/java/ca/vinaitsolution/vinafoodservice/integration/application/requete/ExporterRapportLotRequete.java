package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;

/** Rapport entier d'un lot en CSV, dans la langue demandée (fr-CA, en-CA). */
public record ExporterRapportLotRequete(LocataireId locataire, LotRepriseId lot, String langue) {
}
