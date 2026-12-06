package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CompositionProduiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RecetteId;

import java.util.Optional;

/** Composition prévue d'une recette (couche anticorruption vers le bottin, ADR 0131) ; vide si inconnue ou sans version active. */
public interface CompositionsInventaire {

    Optional<CompositionProduiteVue> composition(LocataireId locataire, RecetteId recette);
}
