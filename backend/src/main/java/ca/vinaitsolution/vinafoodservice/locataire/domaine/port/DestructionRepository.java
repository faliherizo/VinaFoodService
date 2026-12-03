package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;

import java.util.Optional;

/** Demandes et attestations de destruction (registre de la plateforme, portée plateforme). */
public interface DestructionRepository {

    Optional<DemandeDestruction> charger(LocataireId locataire);

    void ajouter(DemandeDestruction demande);

    void attester(DemandeDestruction demande);
}
