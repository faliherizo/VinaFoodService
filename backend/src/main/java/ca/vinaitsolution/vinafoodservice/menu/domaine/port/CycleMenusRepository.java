package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Optional;

/** Cycles de menus du tenant. */
public interface CycleMenusRepository {

    /**
     * Ajoute le cycle, et ses repas composés s'il en reprend (nouvelle version, VF-90).
     *
     * @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante si un autre cycle dérive déjà de la
     *         même version précédente (deux créations simultanées comprises)
     */
    void ajouter(CycleMenus cycle);

    /** Vide pour un cycle inconnu ou d'un autre tenant ; repas composés et suivi compris. */
    Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle);

    /** Enregistre les journées d'exception du cycle (VF-07) ; ni l'état, ni la version, ni les repas. */
    void mettreAJour(CycleMenus cycle);

    /**
     * Enregistre l'état, le suivi (commentaires par cellule et règles figées compris, VF-90) et les repas remplacés du cycle si sa
     * version en base est encore {@code versionLue}, et ajoute à l'historique ses remplacements, dans la même transaction (ADR 0120).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, nommant l'auteur courant
     */
    void enregistrer(CycleMenus cycle, VersionAgregat versionLue);
}
