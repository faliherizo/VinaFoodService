package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.Optional;

public record ActiverTypeIdentifiantCommande(LocataireId locataire, TypeIdentifiantId type,
                                             Optional<String> justification) {
}
