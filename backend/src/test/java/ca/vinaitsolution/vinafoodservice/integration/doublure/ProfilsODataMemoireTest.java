package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;

/** Contrat du profil OData contre la doublure (VF-47). */
class ProfilsODataMemoireTest implements ProfilODataRepositoryContrat {

    private final ProfilsODataMemoire memoire = new ProfilsODataMemoire();

    @Override
    public ProfilODataRepository profilsOData() {
        return memoire;
    }
}
