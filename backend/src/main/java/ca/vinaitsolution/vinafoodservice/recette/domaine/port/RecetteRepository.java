package ca.vinaitsolution.vinafoodservice.recette.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Optional;

/** Recettes du bottin du tenant (agrégat complet : fiche et toutes ses versions). */
public interface RecetteRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.recette.domaine.exception.MetsDejaExistant si le mets est déjà au bottin */
    void ajouter(Recette recette);

    /** Vide pour une recette inconnue ou d'un autre tenant. */
    Optional<Recette> charger(LocataireId locataire, RecetteId recette);

    /**
     * Enregistre la recette si sa version d'agrégat courante est encore {@code versionLue} (ADR 0040) ; écriture conditionnelle.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a devancée
     * @throws ca.vinaitsolution.vinafoodservice.recette.domaine.exception.MetsDejaExistant        si le nouveau mets est déjà pris
     */
    void mettreAJour(Recette recette, VersionAgregat versionLue);
}
