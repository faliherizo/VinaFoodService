package ca.vinaitsolution.vinafoodservice.traiteur.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.Optional;

/**
 * Demandes de traiteur du tenant. Le journal des étapes est en ajout seul : l'écriture n'ajoute que les étapes nouvelles ; la
 * proposition est écrite une seule fois, à l'acceptation.
 */
public interface DemandeTraiteurRepository {

    Optional<DemandeTraiteur> charger(LocataireId locataire, DemandeId id);

    /**
     * Écrit la demande telle que chargée à {@link DemandeTraiteur#versionChargee()} (une demande neuve : 0) et ses étapes nouvelles.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a dépassée
     */
    void enregistrer(DemandeTraiteur demande);
}
