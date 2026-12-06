package ca.vinaitsolution.vinafoodservice.audit.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesContrat;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

class TracesSaisiesAdaptateurTest extends IntegrationPostgres implements TracesSaisiesContrat {

    @Autowired
    private TracesSaisiesRepository ecriture;
    @Autowired
    private TracesSaisiesLecture lecture;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public TracesSaisiesRepository ecriture() {
        return ecriture;
    }

    @Override
    public TracesSaisiesLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }
}
