package ca.vinaitsolution.vinafoodservice.finance.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.FournisseursFacturation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Couche anticorruption vers le port publié des organisations partenaires : le nom d'un fournisseur, rien d'autre. */
@Component
public class FournisseursFacturationAdaptateur implements FournisseursFacturation {

    static final String NATURE_FOURNISSEUR = "FOURNISSEUR";

    private final RepertoirePartenaires partenaires;

    public FournisseursFacturationAdaptateur(RepertoirePartenaires partenaires) {
        this.partenaires = partenaires;
    }

    @Override
    public Optional<String> nom(LocataireId locataire, FournisseurId fournisseur) {
        return partenaires.partenaire(locataire, fournisseur.valeur().toString())
                .filter(partenaire -> NATURE_FOURNISSEUR.equals(partenaire.nature())).map(PartenaireVue::nom);
    }
}
