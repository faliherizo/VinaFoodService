package ca.vinaitsolution.vinafoodservice.cout.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/** Fournisseurs qui desservent un site à une date (le jour de l'horloge si absente). */
public record FournisseursSiteRequete(LocataireId locataire, SiteId site, Optional<LocalDate> jour) {
}
