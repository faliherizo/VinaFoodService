package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers les ports publiés du module organisation : les fournisseurs sont les organisations partenaires de
 * nature {@value #NATURE} (VF-01b), les sites sont les installations du tenant ; aucun de leurs types ne traverse la frontière.
 */
@Component
public class ReferencesTarificationAdaptateur implements ReferencesTarification {

    static final String NATURE = "FOURNISSEUR";

    private final PartenaireLecture partenaires;
    private final RepertoireInstallations installations;

    public ReferencesTarificationAdaptateur(PartenaireLecture partenaires, RepertoireInstallations installations) {
        this.partenaires = partenaires;
        this.installations = installations;
    }

    @Override
    @ReferentielBorne
    public List<ReferenceVue> fournisseurs(LocataireId locataire) {
        return partenaires.partenaires(locataire).stream().filter(partenaire -> NATURE.equals(partenaire.nature()))
                .map(partenaire -> new ReferenceVue(partenaire.id(), partenaire.code(), partenaire.nom())).toList();
    }

    @Override
    @ReferentielBorne
    public List<ReferenceVue> sites(LocataireId locataire) {
        return installations.installations(locataire).stream()
                .map(site -> new ReferenceVue(site.id(), site.code(), site.nom())).toList();
    }
}
