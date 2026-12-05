package ca.vinaitsolution.vinafoodservice.cout.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.Optional;

/** Bornes d'intervalle des types de plat du tenant, versionnées (ADR 0040). */
public interface BornesIntervalleRepository {

    /** Vide : type de plat jamais borné. */
    Optional<BornesIntervalle> charger(LocataireId locataire, TypePlatId typePlat);

    /**
     * Enregistre les bornes si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(BornesIntervalle bornes, VersionAgregat versionLue);
}
