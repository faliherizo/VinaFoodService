package ca.vinaitsolution.vinafoodservice.identite.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/** Couche anticorruption vers le port publié des partenaires du module organisation. */
@Component
public class OrganisationsPartenairesAdaptateur implements OrganisationsPartenaires {

    private final RepertoirePartenaires repertoire;

    public OrganisationsPartenairesAdaptateur(RepertoirePartenaires repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public boolean existe(LocataireId locataire, OrganisationPartenaireId organisation) {
        return repertoire.partenaire(locataire, organisation.valeur().toString()).isPresent();
    }

    @Override
    public Set<UUID> sitesDesservis(LocataireId locataire, OrganisationPartenaireId organisation) {
        return repertoire.sitesDesservis(locataire, organisation.valeur().toString());
    }
}
