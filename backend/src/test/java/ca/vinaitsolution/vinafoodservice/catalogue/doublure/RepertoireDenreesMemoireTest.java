package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;

class RepertoireDenreesMemoireTest implements RepertoireDenreesContrat {

    private final DenreeRepositoryMemoire denrees = new DenreeRepositoryMemoire();
    private final RepertoireDenreesMemoire repertoire = new RepertoireDenreesMemoire(denrees);

    @Override
    public DenreeRepository denrees() {
        return denrees;
    }

    @Override
    public RepertoireDenrees repertoire() {
        return repertoire;
    }
}
