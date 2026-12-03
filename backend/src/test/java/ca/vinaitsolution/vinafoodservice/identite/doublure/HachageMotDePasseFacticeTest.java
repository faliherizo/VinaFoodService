package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;

class HachageMotDePasseFacticeTest implements HachageMotDePasseContrat {

    private final HachageMotDePasseFactice hachage = new HachageMotDePasseFactice();

    @Override
    public HachageMotDePasse hachage() {
        return hachage;
    }
}
