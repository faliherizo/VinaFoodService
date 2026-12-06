package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;

class EchangesMemoireTest implements ConnecteurRepositoryContrat, EchangesRepositoryContrat {

    private final EchangesMemoire memoire = new EchangesMemoire();

    @Override
    public ConnecteurRepository connecteurs() {
        return memoire;
    }

    @Override
    public ListeHotesAutorisesRepository hotes() {
        return memoire;
    }

    @Override
    public ConnecteurLecture lecture() {
        return memoire;
    }

    @Override
    public EchangeRepository journal() {
        return memoire;
    }

    @Override
    public EnvoiBonRepository envois() {
        return memoire;
    }

    @Override
    public AvisLivraisonRepository avis() {
        return memoire;
    }

    @Override
    public EchangeLecture lectureEchanges() {
        return memoire;
    }
}
