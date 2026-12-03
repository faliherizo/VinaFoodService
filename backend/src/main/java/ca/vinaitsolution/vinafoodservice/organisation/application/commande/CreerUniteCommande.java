package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

public record CreerUniteCommande(LocataireId locataire, InstallationId installation, String code, String nom) {
}
