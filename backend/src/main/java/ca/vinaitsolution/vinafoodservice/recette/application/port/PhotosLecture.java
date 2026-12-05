package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.PhotoVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

import java.util.List;
import java.util.Optional;

/** Lecture des photographies d'une recette du tenant (au plus 10, par rang). */
public interface PhotosLecture {

    /** Photographies de la recette par rang ; vide si la recette est inconnue ou d'un autre tenant. */
    Optional<List<PhotoVue>> photos(LocataireId locataire, RecetteId recette);

    /** Vide si la photographie n'appartient pas à cette recette du tenant. */
    Optional<PhotoVue> photo(LocataireId locataire, ReferencePhoto photo);
}
