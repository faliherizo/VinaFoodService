package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;

import java.util.Optional;

/** Protection de l'administration du tenant (ENF-10) : un seul jeu par tenant, remplacé d'un bloc. */
public interface ProtectionAdministrationRepository {

    Optional<ProtectionAdministration> charger(LocataireId locataire);

    void enregistrer(ProtectionAdministration protection);
}
