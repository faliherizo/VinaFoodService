package ca.vinaitsolution.vinafoodservice.inventaire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;

/** Paramètres de l'inventaire du tenant, versionnés (ADR 0040). */
public interface ParametresInventaireRepository {

    /** Les paramètres enregistrés, sinon ceux par défaut (version 0). */
    ParametresInventaire charger(LocataireId locataire);

    /**
     * Enregistre les paramètres si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(ParametresInventaire parametres, VersionAgregat versionLue);
}
