package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;

import java.util.Optional;

/** Stratégie du coût par convive retenue par le tenant (VF-89), versionnée (ADR 0040). */
public interface ParametresCoutRepository {

    /** Vide : le tenant n'a rien fixé. */
    Optional<ParametresCoutConvive> charger(LocataireId locataire);

    /**
     * Enregistre les paramètres si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresCoutConvive parametres, VersionAgregat versionLue);
}
