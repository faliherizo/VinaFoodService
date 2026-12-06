package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.production.doublure.RegistresProductionContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class RegistresProductionAdaptateurTest extends IntegrationPostgres implements RegistresProductionContrat {

    @Autowired
    private ProductionRepository productions;

    @Autowired
    private SurplusRepository surplus;

    @Autowired
    private PerteRepository pertes;

    @Autowired
    private ParametresProductionRepository parametres;

    @Autowired
    private JourneeLecture journee;

    @Autowired
    private RegistresLecture registres;

    @Autowired
    private ParametresProductionLecture lectureParametres;

    @Override
    public ProductionRepository productions() {
        return productions;
    }

    @Override
    public SurplusRepository surplus() {
        return surplus;
    }

    @Override
    public PerteRepository pertes() {
        return pertes;
    }

    @Override
    public ParametresProductionRepository parametres() {
        return parametres;
    }

    @Override
    public JourneeLecture journee() {
        return journee;
    }

    @Override
    public RegistresLecture registres() {
        return registres;
    }

    @Override
    public ParametresProductionLecture lectureParametres() {
        return lectureParametres;
    }
}
