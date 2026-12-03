package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.time.LocalDate;

public record FermerInstallationCommande(LocataireId locataire, InstallationId installation, LocalDate date) {
}
