package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

/** Binaire d'une photographie de recette. */
public record LirePhotoRequete(LocataireId locataire, ReferencePhoto photo) {
}
