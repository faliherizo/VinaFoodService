package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Fournisseurs qui desservent un site au jour (absent : aujourd'hui). */
public record ListerFournisseursRequete(LocataireId locataire, SiteId site, Optional<LocalDate> jour) {
}
