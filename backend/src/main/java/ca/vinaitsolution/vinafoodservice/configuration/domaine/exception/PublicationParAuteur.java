package ca.vinaitsolution.vinafoodservice.configuration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** L'auteur d'un brouillon ne peut pas le publier (séparation des tâches, MT-06 b, règle 3). */
public class PublicationParAuteur extends RegleMetierViolee {

    public static final String CODE = "configuration.formulaire.publication-par-auteur";

    public PublicationParAuteur() {
        super(CODE);
    }
}
