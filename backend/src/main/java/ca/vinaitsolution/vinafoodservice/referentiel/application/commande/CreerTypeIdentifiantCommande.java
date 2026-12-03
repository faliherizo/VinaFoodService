package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Optional;

/** Intention de créer un type d'identifiant ; les valeurs sont brutes, le validator les convertit en objets valeur. */
public record CreerTypeIdentifiantCommande(LocataireId locataire, String code, Map<String, String> libelles,
                                           String portee, String algorithmeValidation,
                                           Optional<String> parametreValidation, String sensibilite,
                                           Optional<Integer> caracteresVisibles, boolean estUnique, boolean exigeMotifDemasquage) {
}
