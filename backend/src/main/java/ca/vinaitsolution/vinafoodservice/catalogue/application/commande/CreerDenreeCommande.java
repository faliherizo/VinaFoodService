package ca.vinaitsolution.vinafoodservice.catalogue.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Nouvelle denrée telle que reçue (EF-29) ; le gestionnaire valide tout ensemble. L'auteur en devient la première révision. */
public record CreerDenreeCommande(LocataireId locataire, String code, String nom, Optional<UUID> categorieId,
                                  Optional<UUID> unitePrincipaleId, Acteur auteur) {
}
