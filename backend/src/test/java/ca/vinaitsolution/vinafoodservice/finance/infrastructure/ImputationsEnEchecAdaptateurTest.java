package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ImputationsEnEchecContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** La file de reprise des imputations tient le contrat de la doublure sur PostgreSQL réel, sous RLS forcée (VF-41, ADR 0169). */
class ImputationsEnEchecAdaptateurTest extends IntegrationPostgres implements ImputationsEnEchecContrat {

    @Autowired
    private ImputationsEnEchecRepository file;

    @Autowired
    private ImputationsEnEchecLecture lecture;

    @Override
    public ImputationsEnEchecRepository file() {
        return file;
    }

    @Override
    public ImputationsEnEchecLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }
}
