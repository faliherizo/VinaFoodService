package ca.vinaitsolution.vinafoodservice.traiteur.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;

import java.util.Optional;

/** Paramètres d'imputation des services de traiteur du tenant, versionnés (ADR 0040, ADR 0176). */
public interface ImputationTraiteurRepository {

    /** Vide si le tenant n'en a jamais enregistré. */
    Optional<ImputationTraiteur> charger(LocataireId locataire);

    /**
     * Écrit catégorie et forfaits (remplacés en bloc) à la condition que la version enregistrée soit encore {@code versionLue}
     * (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ImputationTraiteur imputation, VersionAgregat versionLue);
}
