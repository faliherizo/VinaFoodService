package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Factures à payer d'un exercice (par défaut le courant), avec leurs débours ; site facultatif. */
public record ListerComptesAPayerRequete(LocataireId locataire, ListerEcrituresRequete.Filtre filtre, Pagination pagination) {
}
