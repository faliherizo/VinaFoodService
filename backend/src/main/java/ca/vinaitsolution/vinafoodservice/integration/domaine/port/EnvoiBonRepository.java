package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Boîte d'envoi des bons par API (EF-37, ADR 0157) : un envoi par commande et par avenant (VF-92). */
public interface EnvoiBonRepository {

    /** Programme l'envoi ; faux, sans rien écrire, si ce bon (commande et avenant) a déjà le sien (idempotence). */
    boolean programmer(EnvoiBon envoi);

    /**
     * Réserve au plus {@code limite} envois dus : leur prochain essai est repoussé de {@code bail} avant tout appel réseau, pour qu'une
     * seconde instance ne les envoie pas en même temps ; ils sont rendus tels que réservés, et l'issue de l'essai est ensuite enregistrée.
     */
    List<EnvoiBon> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite);

    Optional<EnvoiBon> charger(LocataireId locataire, EnvoiBonId envoi);

    /** L'envoi de ce bon (commande et avenant) ; vide s'il n'a jamais été programmé. */
    Optional<EnvoiBon> charger(LocataireId locataire, ReferenceBon bon);

    /** Enregistre le suivi de l'envoi (état, essais, prochain essai, code, accusé). */
    void enregistrer(EnvoiBon envoi);
}
