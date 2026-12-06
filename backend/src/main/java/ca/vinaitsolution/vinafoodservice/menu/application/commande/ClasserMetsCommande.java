package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Familles d'aliments d'un mets (0 à 5), sur la version lue du classement (0 : jamais classé). */
public record ClasserMetsCommande(LocataireId locataire, RecetteId recette, List<UUID> familles, VersionAgregat versionLue,
                                  Acteur auteur) {

    /** Familles telles que saisies : ni dédupliquées ni filtrées, pour que la validation refuse un doublon ou une valeur absente. */
    public ClasserMetsCommande {
        familles = Collections.unmodifiableList(new ArrayList<>(familles));
    }
}
