package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.OrganisationsPartenairesContrat;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contrat du port vers les organisations partenaires contre le module organisation réel, sur PostgreSQL. */
class OrganisationsPartenairesAdaptateurTest extends IntegrationPostgres implements OrganisationsPartenairesContrat {

    @Autowired
    private OrganisationsPartenaires organisations;

    @Autowired
    private PartenaireRepository partenaires;

    @Autowired
    private AffectationRepository affectations;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private Horloge horloge;

    @Override
    public OrganisationsPartenaires organisations() {
        return organisations;
    }

    @Override
    public OrganisationPartenaireId prestataireDesservant(LocataireId locataire, UUID site) {
        OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE, "BOREALE");
        partenaires.ajouter(prestataire);
        Installation installation = installations.charger(locataire, new InstallationId(site)).orElseThrow();
        affectations.ajouter(prestataire.affecter(new AffectationId(UUID.randomUUID()), installation,
                new PeriodeAffectation(horloge.aujourdhui().minusDays(1), Optional.empty()), List.of()));
        return new OrganisationPartenaireId(prestataire.id().valeur());
    }

    @Override
    public OrganisationPartenaireId fournisseur(LocataireId locataire) {
        OrganisationPartenaire fournisseur = OrganisationFabrique.partenaire(locataire, NaturePartenaire.FOURNISSEUR, "DENREES");
        partenaires.ajouter(fournisseur);
        return new OrganisationPartenaireId(fournisseur.id().valeur());
    }

    @Override
    public UUID site(LocataireId locataire) {
        Installation camp = OrganisationFabrique.installation(locataire, "CAMP");
        installations.ajouter(camp);
        return camp.id().valeur();
    }
}
