package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Liens de réinitialisation en cours (empreinte seule), un au plus par compte. */
public interface LienReinitialisationRepository {

    /** Remplace le lien en cours du compte, s'il y en a un. */
    void remplacer(LienReinitialisation lien);

    Optional<LienReinitialisation> parEmpreinte(LocataireId locataire, String empreinte);

    Optional<LienReinitialisation> duCompte(LocataireId locataire, UtilisateurId utilisateur);

    /** Consomme le lien : une seule consommation réussit, même en concurrence. */
    boolean consommer(LienReinitialisation lien);
}
