package ca.vinaitsolution.vinafoodservice.tarification.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;

import java.util.Optional;

/** Paramètres de tarification du tenant, versionnés (ADR 0040) ; vide : jamais enregistrés. */
public interface ParametresTarificationRepository {

    Optional<ParametresTarification> charger(LocataireId locataire);

    /**
     * Enregistre les paramètres si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(ParametresTarification parametres, VersionAgregat versionLue);
}
