package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;

class ComptabiliteMemoireTest implements ComptabiliteRepositoryContrat {

    private final ComptabiliteMemoire memoire = new ComptabiliteMemoire();

    @Override
    public ConnecteurComptableRepository connecteursComptables() {
        return memoire;
    }

    @Override
    public CorrespondanceRepository correspondancesComptables() {
        return memoire;
    }

    @Override
    public EnvoiComptableRepository envoisComptables() {
        return memoire;
    }

    @Override
    public ChargementComptableRepository chargementsComptables() {
        return memoire;
    }

    @Override
    public ConnecteurComptableLecture lectureComptable() {
        return memoire;
    }
}
