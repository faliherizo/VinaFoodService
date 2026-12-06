package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Connecteur financier du tenant, sa santé et la planification de ses chargements (VF-27, ADR 0161). */
public interface ConnecteurComptableRepository {

    Optional<ConnecteurComptable> charger(LocataireId locataire);

    /**
     * Enregistre le réglage sur la version lue (0 : premier réglage).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version a changé
     */
    void enregistrer(ConnecteurComptable connecteur, VersionAgregat versionLue);

    /** Santé des échanges ; neuve si aucun échange n'a eu lieu. */
    SanteConnecteur sante(LocataireId locataire);

    void noterSante(LocataireId locataire, SanteConnecteur sante);

    /**
     * Chargements échus du connecteur actif (cadence non nulle, échange assuré, prochain chargement passé ou jamais fixé) : leur prochain
     * chargement est repoussé de {@code bail} avant tout appel, pour qu'une seconde instance ne les serve pas en même temps.
     */
    List<TypeChargement> reserverChargements(LocataireId locataire, Instant maintenant, Duration bail);

    /** Fixe le prochain chargement planifié de ces données ; vide : à la demande seulement. */
    void programmerChargement(LocataireId locataire, TypeChargement type, Optional<Instant> prochain);
}
