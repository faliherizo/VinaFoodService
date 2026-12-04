package ca.vinaitsolution.vinafoodservice.tarification.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;

import java.util.Optional;

/** Contrats d'approvisionnement du tenant ; leurs sites et leurs prix convenus ne sont jamais supprimés. */
public interface ContratRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise si le numéro est pris */
    void ajouter(Contrat contrat);

    Optional<Contrat> charger(LocataireId locataire, ContratId contrat);

    /**
     * Enregistre les prix convenus ajoutés si la version en base est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void mettreAJour(Contrat contrat, VersionAgregat versionLue);
}
