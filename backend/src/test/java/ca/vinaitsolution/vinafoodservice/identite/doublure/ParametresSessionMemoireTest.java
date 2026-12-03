package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;

class ParametresSessionMemoireTest implements ParametresSessionContrat {

    private final ParametresSessionMemoire memoire = new ParametresSessionMemoire();

    @Override
    public ParametresSessionRepository parametres() {
        return memoire;
    }
}
