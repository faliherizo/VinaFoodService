package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;

class TypeIdentifiantRepositoryMemoireTest implements TypeIdentifiantRepositoryContrat {

    private final TypeIdentifiantRepositoryMemoire repository = new TypeIdentifiantRepositoryMemoire();

    @Override
    public TypeIdentifiantRepository repository() {
        return repository;
    }
}
