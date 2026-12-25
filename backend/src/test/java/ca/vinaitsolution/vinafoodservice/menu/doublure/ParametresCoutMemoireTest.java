package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;

/** La doublure des paramètres du coût par convive respecte le contrat du port. */
class ParametresCoutMemoireTest implements ParametresCoutContrat {

    private final ParametresCoutMemoire parametres = new ParametresCoutMemoire();

    @Override
    public ParametresCoutRepository repository() {
        return parametres;
    }

    @Override
    public ParametresCoutLecture lecture() {
        return parametres;
    }
}
