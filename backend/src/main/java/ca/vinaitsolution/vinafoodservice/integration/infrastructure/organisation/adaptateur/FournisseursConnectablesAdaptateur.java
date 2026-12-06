package ca.vinaitsolution.vinafoodservice.integration.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Couche anticorruption vers le port publié des partenaires de l'organisation : un fournisseur est une organisation partenaire de nature
 * {@value #NATURE} (VF-01b) ; aucun type du module organisation ne traverse la frontière.
 */
@Component
public class FournisseursConnectablesAdaptateur implements FournisseursConnectables {

    static final String NATURE = "FOURNISSEUR";

    private final PartenaireLecture partenaires;

    public FournisseursConnectablesAdaptateur(PartenaireLecture partenaires) {
        this.partenaires = partenaires;
    }

    @Override
    @ReferentielBorne
    public List<FournisseurConnectableVue> fournisseurs(LocataireId locataire) {
        return partenaires.partenaires(locataire).stream().filter(partenaire -> NATURE.equals(partenaire.nature()))
                .map(FournisseursConnectablesAdaptateur::vue).toList();
    }

    @Override
    public Optional<FournisseurConnectableVue> fournisseur(LocataireId locataire, FournisseurId fournisseur) {
        return fournisseurs(locataire).stream().filter(trouve -> trouve.id().equals(fournisseur.valeur())).findFirst();
    }

    private static FournisseurConnectableVue vue(PartenaireVue partenaire) {
        return new FournisseurConnectableVue(partenaire.id(), partenaire.code(), partenaire.nom());
    }
}
