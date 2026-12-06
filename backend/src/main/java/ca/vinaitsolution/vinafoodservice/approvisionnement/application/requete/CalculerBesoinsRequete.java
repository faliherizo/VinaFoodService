package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/** Besoins d'un site du premier au dernier jour inclus (1 à 31 jours) ; jours absents : refus par champ (400). */
public record CalculerBesoinsRequete(LocataireId locataire, SiteId site, LocalDate du, LocalDate au) {
}
