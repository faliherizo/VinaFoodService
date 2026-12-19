package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;

import java.util.Optional;
import java.util.Set;

/** Demandes de crédit ou de charge du tenant : lignes en ajout seul, suivi sur la version lue (ADR 0040, 0147). */
public interface DemandeAjustementRepository {

    /**
     * Ajoute une demande préparée et ses lignes.
     *
     * @throws ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee si une de ses lignes est déjà portée par
     *         une demande non refusée de la même facture (garanti par le stockage, même entre deux préparations simultanées)
     */
    void ajouter(DemandeAjustement demande);

    Optional<DemandeAjustement> charger(LocataireId locataire, DemandeId demande);

    /**
     * Écrit le suivi de la demande à la condition que sa version enregistrée soit encore {@code versionLue} ; une demande refusée
     * libère ses lignes.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(DemandeAjustement demande, VersionAgregat versionLue);

    /** Denrées de la facture déjà portées par une demande qui n'a pas été refusée. */
    Set<DenreeId> denreesDemandees(LocataireId locataire, FactureId facture);
}
