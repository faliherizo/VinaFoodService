package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;

/** La doublure des paramètres de la popularité (VF-17) respecte le contrat du port. */
class ParametresPopulariteMemoireTest implements ParametresPopulariteRepositoryContrat {

    private final ParametresPopulariteMemoire parametres = new ParametresPopulariteMemoire();

    @Override
    public ParametresPopulariteRepository parametres() {
        return parametres;
    }
}
