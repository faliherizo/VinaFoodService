package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.SuccessionAppartenances;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Historique des appartenances des utilisateurs du tenant aux organisations (ADR 0201) : au plus une période en cours par utilisateur. */
public interface AppartenanceOrganisationRepository {

    /** Période sans fin de l'utilisateur ; vide s'il n'en a aucune (ou dans un autre tenant). */
    Optional<AppartenanceOrganisation> enCours(LocataireId locataire, UtilisateurId utilisateur);

    /**
     * Écrit le changement décidé par {@link SuccessionAppartenances}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AppartenanceModifieeEntreTemps si la période en cours
     *         lue n'est plus en cours, ou si une autre l'a précédé
     */
    void appliquer(LocataireId locataire, SuccessionAppartenances.Changement changement);
}
