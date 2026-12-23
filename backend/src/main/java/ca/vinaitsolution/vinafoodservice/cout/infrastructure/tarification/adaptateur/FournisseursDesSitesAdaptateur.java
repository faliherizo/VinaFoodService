package ca.vinaitsolution.vinafoodservice.cout.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursDesSites;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Fournisseurs des sites vus du coût : ceux des contrats non échus qui desservent chaque site, lus en une fois (tarification). */
@Component
public class FournisseursDesSitesAdaptateur implements FournisseursDesSites {

    private final TarifsPublies tarifs;

    public FournisseursDesSitesAdaptateur(TarifsPublies tarifs) {
        this.tarifs = tarifs;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites (CoutsHistoriques.SITES_MAX) ; une requête")
    public Map<SiteId, Set<FournisseurId>> fournisseurs(LocataireId locataire, Set<SiteId> sites, LocalDate jour) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        return tarifs.fournisseursDesservantParSite(locataire, sites.stream().map(site -> site.valeur().toString())
                        .collect(Collectors.toSet()), jour).entrySet().stream()
                .collect(Collectors.toMap(entree -> new SiteId(entree.getKey()),
                        entree -> entree.getValue().stream().map(FournisseurId::new).collect(Collectors.toSet())));
    }
}
