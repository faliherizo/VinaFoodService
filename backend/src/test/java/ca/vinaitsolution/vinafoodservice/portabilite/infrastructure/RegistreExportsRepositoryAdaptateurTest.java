package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure;

import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinafoodservice.portabilite.doublure.RegistreExportsContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du registre des exports contre Spring Data JPA et PostgreSQL (RLS forcée). */
class RegistreExportsRepositoryAdaptateurTest extends IntegrationPostgres implements RegistreExportsContrat {

    @Autowired
    private RegistreExportsRepository registre;

    @Autowired
    private ExportLecture lecture;

    @Override
    public RegistreExportsRepository registre() {
        return registre;
    }

    @Override
    public ExportLecture lecture() {
        return lecture;
    }
}
