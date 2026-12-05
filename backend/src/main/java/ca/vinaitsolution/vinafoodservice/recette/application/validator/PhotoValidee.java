package ca.vinaitsolution.vinafoodservice.recette.application.validator;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TexteRemplacement;

/** Dépôt admis : texte de remplacement valide et format reconnu dans les octets. */
public record PhotoValidee(TexteRemplacement texte, FormatImage format) {
}
