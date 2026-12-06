package ca.vinaitsolution.vinafoodservice.traiteur.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;

import java.util.Optional;

/** Paramètres du service de traiteur du tenant, versionnés (ADR 0040). */
public interface ParametresTraiteurRepository {

    Optional<ParametresTraiteur> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresTraiteur parametres, VersionAgregat versionLue);
}
