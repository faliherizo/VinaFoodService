package ca.vinaitsolution.vinafoodservice.cout.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoirePartenaires;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Fournisseurs du site vus du coût : ceux des contrats non échus qui desservent le site (tarification), nommés par l'organisation
 * partenaire (organisation). Un fournisseur que l'organisation ne connaît plus garde son identifiant, sans nom.
 */
@Component
public class FournisseursSiteAdaptateur implements FournisseursSite {

    private static final Comparator<FournisseurSiteVue> ORDRE = Comparator.comparing((FournisseurSiteVue vue) -> vue.nom().orElse(""))
            .thenComparing(FournisseurSiteVue::id);

    private final TarifsPublies tarifs;
    private final RepertoirePartenaires partenaires;

    public FournisseursSiteAdaptateur(TarifsPublies tarifs, RepertoirePartenaires partenaires) {
        this.tarifs = tarifs;
        this.partenaires = partenaires;
    }

    @Override
    public List<FournisseurSiteVue> fournisseurs(LocataireId locataire, SiteId site, LocalDate jour) {
        return tarifs.fournisseursDesservant(locataire, site.valeur().toString(), jour).stream()
                .map(fournisseur -> new FournisseurSiteVue(fournisseur, nom(locataire, fournisseur))).sorted(ORDRE).toList();
    }

    private Optional<String> nom(LocataireId locataire, UUID fournisseur) {
        return partenaires.partenaire(locataire, fournisseur.toString()).map(PartenaireVue::nom);
    }
}
