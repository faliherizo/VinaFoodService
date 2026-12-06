package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ReferencesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferenceFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Référentiels de l'écran des transferts (ADR 0005, 0101) : types de charges internes et unités désignés par le tenant, sites du
 * tenant avec ceux que l'utilisateur lit et ceux d'où il peut envoyer, seuil d'approbation ; un rôle non désigné est nommé.
 */
public class ReferencesFinanceGestionnaire {

    private final ReferencesFinance references;
    private final SitesFinance sites;
    private final ParametresFinanceLecture parametres;
    private final PorteeUtilisateur portee;

    public ReferencesFinanceGestionnaire(ReferencesFinance references, SitesFinance sites, ParametresFinanceLecture parametres,
                                         PorteeUtilisateur portee) {
        this.references = references;
        this.sites = sites;
        this.parametres = parametres;
        this.portee = portee;
    }

    @LectureComposeeBornee(borne = "deux référentiels bornés (≤ 200 valeurs chacun) et les sites du tenant (≤ 200)")
    public ReferencesFinanceVue traiter(ReferencesFinanceRequete requete) {
        LocataireId locataire = requete.locataire();
        List<String> manquants = new ArrayList<>();
        List<ReferenceFinanceVue> types = valeurs(locataire, ReferencesFinance.ROLE_TYPES_CHARGE, manquants);
        List<ReferenceFinanceVue> unites = valeurs(locataire, ReferencesFinance.ROLE_UNITES, manquants);
        List<SiteFinanceVue> tous = sites.sites(locataire);
        return new ReferencesFinanceVue(types, unites, new ReferencesFinanceVue.Sites(tous, autorises(tous, PermissionFinance.LIRE),
                autorises(tous, PermissionFinance.TRANSFERER)), parametres.parametres(locataire)
                .flatMap(ParametresFinanceVue::seuilApprobation), manquants);
    }

    private List<UUID> autorises(List<SiteFinanceVue> tous, PermissionFinance permission) {
        return tous.stream().map(SiteFinanceVue::id).filter(id -> portee.autorise(permission.code(), id.toString())).toList();
    }

    private List<ReferenceFinanceVue> valeurs(LocataireId locataire, String role, List<String> manquants) {
        Optional<List<ReferenceFinanceVue>> designees = references.valeurs(locataire, role);
        if (designees.isEmpty()) {
            manquants.add(role);
        }
        return designees.orElseGet(List::of);
    }
}
