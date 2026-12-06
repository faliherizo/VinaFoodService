package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Optional;

/** Commence une prise d'inventaire d'un site, à une périodicité du tenant (EF-32). */
public record CommencerPriseCommande(LocataireId locataire, SiteId site, Optional<PeriodiciteId> periodicite, Acteur auteur) {
}
