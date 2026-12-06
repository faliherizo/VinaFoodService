package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;

class RegistresProductionMemoireTest implements RegistresProductionContrat {

    private final RegistresProductionMemoire memoire = new RegistresProductionMemoire();

    @Override
    public ProductionRepository productions() {
        return memoire;
    }

    @Override
    public SurplusRepository surplus() {
        return memoire;
    }

    @Override
    public PerteRepository pertes() {
        return memoire;
    }

    @Override
    public ParametresProductionRepository parametres() {
        return memoire;
    }

    @Override
    public JourneeLecture journee() {
        return memoire;
    }

    @Override
    public RegistresLecture registres() {
        return memoire;
    }

    @Override
    public ParametresProductionLecture lectureParametres() {
        return memoire;
    }
}
