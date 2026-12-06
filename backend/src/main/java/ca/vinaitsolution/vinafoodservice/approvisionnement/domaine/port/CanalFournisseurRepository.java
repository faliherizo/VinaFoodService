package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Canaux d'envoi des fournisseurs du tenant (écriture). */
public interface CanalFournisseurRepository {

    /**
     * Crée le canal (version lue 0) ou le remplace si sa version en base est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(CanalFournisseur canal, VersionAgregat versionLue);
}
