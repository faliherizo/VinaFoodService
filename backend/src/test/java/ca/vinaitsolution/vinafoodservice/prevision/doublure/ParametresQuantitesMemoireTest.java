package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;

/** La doublure des paramètres des quantités recommandées (VF-18) respecte le contrat du port. */
class ParametresQuantitesMemoireTest implements ParametresQuantitesRepositoryContrat {

    private final ParametresQuantitesMemoire parametres = new ParametresQuantitesMemoire();

    @Override
    public ParametresQuantitesRepository parametres() {
        return parametres;
    }
}
