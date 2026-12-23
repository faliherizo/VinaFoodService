package ca.vinaitsolution.vinafoodservice.incident.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;

import java.util.Optional;

/** Seuils de détection fixés par le tenant ; absents, ceux de la plateforme s'appliquent. */
public interface SeuilsDetectionRepository {

    Optional<SeuilsDetection> charger(LocataireId locataire);

    void enregistrer(LocataireId locataire, SeuilsDetection seuils);
}
