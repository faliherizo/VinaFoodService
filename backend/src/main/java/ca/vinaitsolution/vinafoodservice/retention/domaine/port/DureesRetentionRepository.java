package ca.vinaitsolution.vinafoodservice.retention.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;

/** Politique de rétention du tenant : une par tenant, aucune durée par défaut. */
public interface DureesRetentionRepository {

    DureesRetention charger(LocataireId locataire);

    void enregistrer(DureesRetention politique);
}
