package ca.vinaitsolution.vinafoodservice.portabilite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ExporterTenantCommande(LocataireId locataire, String motif, Acteur acteur) {
}
