package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Plafond de licences nommées de l'offre du tenant (MT-10 b, ADR 0020) ; absent : aucune limite (sans offre ou sans plafond). */
public interface PlafondLicences {

    Optional<Integer> plafond(LocataireId locataire);
}
