package ca.vinaitsolution.vinafoodservice.incident.infrastructure;

import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentRegistresContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des registres d'incident contre Spring Data JPA et PostgreSQL (RLS forcée). */
class IncidentAdaptateursTest extends IntegrationPostgres implements IncidentRegistresContrat {

    @Autowired
    private EvenementSecuriteRepository evenements;

    @Autowired
    private EvenementSecuriteLecture lecture;

    @Autowired
    private ParametresDetectionRepository seuils;

    @Override
    public EvenementSecuriteRepository evenements() {
        return evenements;
    }

    @Override
    public EvenementSecuriteLecture lecture() {
        return lecture;
    }

    @Override
    public ParametresDetectionRepository seuils() {
        return seuils;
    }
}
