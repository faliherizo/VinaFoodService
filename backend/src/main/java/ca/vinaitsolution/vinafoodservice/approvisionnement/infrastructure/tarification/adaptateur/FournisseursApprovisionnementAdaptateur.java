package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Fournisseurs vus de l'approvisionnement : ceux des contrats non échus qui desservent le site (tarification), nommés par l'organisation
 * partenaire (organisation) ; un fournisseur que l'organisation ne connaît plus n'est pas proposé.
 */
@Component
public class FournisseursApprovisionnementAdaptateur implements FournisseursApprovisionnement {

    static final String NATURE_FOURNISSEUR = "FOURNISSEUR";
    private static final Comparator<FournisseurVue> ORDRE = Comparator.comparing(FournisseurVue::nom).thenComparing(FournisseurVue::id);

    private final TarifsPublies tarifs;
    private final RepertoirePartenaires partenaires;

    public FournisseursApprovisionnementAdaptateur(TarifsPublies tarifs, RepertoirePartenaires partenaires) {
        this.tarifs = tarifs;
        this.partenaires = partenaires;
    }

    @Override
    public List<FournisseurVue> desservant(LocataireId locataire, SiteId site, LocalDate jour) {
        return tarifs.fournisseursDesservant(locataire, site.valeur().toString(), jour).stream()
                .flatMap(fournisseur -> fournisseur(locataire, new FournisseurId(fournisseur)).stream()).sorted(ORDRE).toList();
    }

    @Override
    public Optional<FournisseurVue> fournisseur(LocataireId locataire, FournisseurId fournisseur) {
        return partenaires.partenaire(locataire, fournisseur.valeur().toString())
                .filter(partenaire -> NATURE_FOURNISSEUR.equals(partenaire.nature()))
                .map(partenaire -> new FournisseurVue(partenaire.id(), partenaire.nom()));
    }
}
