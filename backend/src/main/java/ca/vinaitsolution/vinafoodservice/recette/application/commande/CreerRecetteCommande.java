package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Nouvelle recette telle que reçue (EF-01) : mets, type de plat, portions de base ; l'auteur en signe la première révision. */
public record CreerRecetteCommande(LocataireId locataire, ModifierFicheRecetteCommande.Saisie fiche, Optional<Integer> portionsBase,
                                   Acteur auteur) {

    /** Raccourci des tests et de l'API : la fiche saisie à partir de ses deux champs. */
    public static ModifierFicheRecetteCommande.Saisie fiche(String nom, Optional<UUID> typePlatId) {
        return new ModifierFicheRecetteCommande.Saisie(nom, typePlatId);
    }
}
