package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Optional;

/** Une version, mise à l'échelle pour {@code portions} (par défaut ses portions de base). */
public record LireVersionRequete(LocataireId locataire, RecetteId recette, int numero, Optional<Integer> portions) {
}
