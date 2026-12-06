package ca.vinaitsolution.vinafoodservice.production.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;

/** Productions d'un site pour un jour. */
public record JourneeProductionRequete(LocataireId locataire, SiteId site, LocalDate jour) {
}
