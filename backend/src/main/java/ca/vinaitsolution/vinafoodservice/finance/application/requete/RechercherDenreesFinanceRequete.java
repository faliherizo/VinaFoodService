package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Recherche de denrées à transférer : au moins deux caractères. */
public record RechercherDenreesFinanceRequete(LocataireId locataire, Optional<String> texte) {
}
