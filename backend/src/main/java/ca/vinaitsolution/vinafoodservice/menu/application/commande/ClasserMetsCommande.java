package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.Set;
import java.util.UUID;

/** Familles d'aliments d'un mets (0 à 5), sur la version lue du classement (0 : jamais classé). */
public record ClasserMetsCommande(LocataireId locataire, RecetteId recette, Set<UUID> familles, VersionAgregat versionLue,
                                  Acteur auteur) {

    public ClasserMetsCommande {
        familles = Set.copyOf(familles);
    }
}
