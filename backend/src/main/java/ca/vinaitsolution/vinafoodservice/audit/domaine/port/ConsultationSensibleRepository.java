package ca.vinaitsolution.vinafoodservice.audit.domaine.port;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.ConsultationSensible;

/** Journal de consultation : ajout seulement (aucune modification, aucune suppression hors rétention). */
public interface ConsultationSensibleRepository {

    void ajouter(ConsultationSensible consultation);
}
