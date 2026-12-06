package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;

class ReprisesMemoireTest implements LotRepriseRepositoryContrat, LotRepriseLectureContrat {

    private final ReprisesMemoire memoire = new ReprisesMemoire();

    @Override
    public LotRepriseRepository depot() {
        return memoire;
    }

    @Override
    public LotRepriseRepository ecriture() {
        return memoire;
    }

    @Override
    public LotRepriseLecture lecture() {
        return memoire;
    }
}
