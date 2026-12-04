package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.FournisseursCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Couche anticorruption vers le port publié du module organisation : les fournisseurs sont les organisations partenaires de
 * nature {@value #NATURE} (VF-01b), dans l'ordre de leur code.
 */
@Component
public class FournisseursCatalogueAdaptateur implements FournisseursCatalogue {

    static final String NATURE = "FOURNISSEUR";

    private final PartenaireLecture partenaires;

    public FournisseursCatalogueAdaptateur(PartenaireLecture partenaires) {
        this.partenaires = partenaires;
    }

    @Override
    @ReferentielBorne
    public List<FournisseurVue> fournisseurs(LocataireId locataire) {
        return partenaires.partenaires(locataire).stream().filter(partenaire -> NATURE.equals(partenaire.nature()))
                .map(partenaire -> new FournisseurVue(partenaire.id(), partenaire.code(), partenaire.nom())).toList();
    }
}
