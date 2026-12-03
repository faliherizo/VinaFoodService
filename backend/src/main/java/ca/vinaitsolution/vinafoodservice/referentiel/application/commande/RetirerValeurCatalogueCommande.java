package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;

public record RetirerValeurCatalogueCommande(LocataireId locataire, CatalogueId catalogue, ValeurCatalogueId valeur,
                                             LocalDate date) {
}
