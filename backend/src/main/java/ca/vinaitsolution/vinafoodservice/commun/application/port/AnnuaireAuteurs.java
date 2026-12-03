package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Nom affiché d'une personne du tenant, pour nommer l'auteur d'une version (ADR 0040) ; vide si aucun compte ne porte ce sujet. */
public interface AnnuaireAuteurs {

    Optional<String> nomAffiche(LocataireId locataire, Acteur auteur);
}
