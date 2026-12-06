package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure;

import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.DemandesTraiteurContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class DemandesTraiteurAdaptateurTest extends IntegrationPostgres implements DemandesTraiteurContrat {

    @Autowired
    private DemandeTraiteurRepository demandes;

    @Autowired
    private ParametresTraiteurRepository parametres;

    @Autowired
    private DemandesLecture lecture;

    @Autowired
    private ParametresTraiteurLecture lectureParametres;

    @Override
    public DemandeTraiteurRepository demandes() {
        return demandes;
    }

    @Override
    public ParametresTraiteurRepository parametres() {
        return parametres;
    }

    @Override
    public DemandesLecture lecture() {
        return lecture;
    }

    @Override
    public ParametresTraiteurLecture lectureParametres() {
        return lectureParametres;
    }
}
