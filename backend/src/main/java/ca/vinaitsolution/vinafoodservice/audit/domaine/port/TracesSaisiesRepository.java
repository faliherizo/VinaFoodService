package ca.vinaitsolution.vinafoodservice.audit.domaine.port;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Journal des saisies du tenant (EF-62), en ajout seul : une trace ne se modifie ni ne s'efface. */
public interface TracesSaisiesRepository {

    void ajouter(LocataireId locataire, TraceSaisie trace);
}
