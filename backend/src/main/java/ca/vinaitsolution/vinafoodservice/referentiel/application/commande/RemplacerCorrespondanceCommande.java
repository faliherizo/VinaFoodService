package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;

public record RemplacerCorrespondanceCommande(LocataireId locataire, CatalogueId catalogue,
                                              CorrespondanceId correspondance, ValeurCatalogueId nouvelleValeur,
                                              LocalDate date) {
}
