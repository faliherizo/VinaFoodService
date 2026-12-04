package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

import java.util.Set;
import java.util.UUID;

class OrganisationsPartenairesFixesTest implements OrganisationsPartenairesContrat {

    private final OrganisationsPartenairesFixes fixes = new OrganisationsPartenairesFixes();

    @Override
    public OrganisationsPartenaires organisations() {
        return fixes;
    }

    @Override
    public OrganisationPartenaireId prestataireDesservant(LocataireId locataire, UUID site) {
        UUID prestataire = UUID.randomUUID();
        fixes.inscrire(locataire, prestataire, Set.of(site));
        return new OrganisationPartenaireId(prestataire);
    }

    @Override
    public OrganisationPartenaireId fournisseur(LocataireId locataire) {
        UUID fournisseur = UUID.randomUUID();
        fixes.inscrireFournisseur(locataire, fournisseur);
        return new OrganisationPartenaireId(fournisseur);
    }

    @Override
    public UUID site(LocataireId locataire) {
        return UUID.randomUUID();
    }
}
