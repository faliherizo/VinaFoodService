package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;

import java.util.Optional;

public interface ParametresSessionRepository {

    void enregistrer(ParametresSession parametres);

    Optional<ParametresSession> charger(LocataireId locataire);
}
