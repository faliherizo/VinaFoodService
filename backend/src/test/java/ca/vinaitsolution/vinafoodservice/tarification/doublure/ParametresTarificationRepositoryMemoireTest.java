package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;

class ParametresTarificationRepositoryMemoireTest implements ParametresTarificationRepositoryContrat {

    private final ParametresTarificationRepositoryMemoire memoire = new ParametresTarificationRepositoryMemoire();

    @Override
    public ParametresTarificationRepository parametres() {
        return memoire;
    }
}
