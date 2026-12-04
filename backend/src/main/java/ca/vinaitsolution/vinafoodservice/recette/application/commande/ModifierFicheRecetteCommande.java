package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Optional;
import java.util.UUID;

/** Mets et type de plat d'une recette, saisis sur la version d'agrégat {@code versionLue} (ADR 0040). */
public record ModifierFicheRecetteCommande(LocataireId locataire, RecetteId recette, Saisie saisie, VersionAgregat versionLue,
                                           Acteur auteur) {

    /** La fiche telle que reçue. */
    public record Saisie(String nom, Optional<UUID> typePlatId) {
    }
}
