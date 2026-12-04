package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.time.LocalDate;

/** Fermeture d'un site à une date (MT-03) ; l'auteur signe la révision qui en résulte (ADR 0040). */
public record FermerInstallationCommande(LocataireId locataire, InstallationId installation, LocalDate date, Acteur auteur) {
}
