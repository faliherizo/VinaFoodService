package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ReferencesTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferenceTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferencesTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Référentiels d'une demande : types de service et unités désignés par le tenant, sites ouverts où l'utilisateur demande ou lit les
 * demandes (portée d'organisation), délai minimal du tenant, activation de l'avis au résident par courriel, et rôles que le tenant
 * n'a pas encore désignés.
 */
public class ReferencesTraiteurGestionnaire {

    private final ReferencesTraiteur references;
    private final SitesTraiteur sites;
    private final PorteeUtilisateur portee;
    private final ParametresTraiteurLecture parametres;

    public ReferencesTraiteurGestionnaire(ReferencesTraiteur references, SitesTraiteur sites, PorteeUtilisateur portee,
                                          ParametresTraiteurLecture parametres) {
        this.references = references;
        this.sites = sites;
        this.portee = portee;
        this.parametres = parametres;
    }

    @LectureComposeeBornee(borne = "deux catalogues désignés (référentiels bornés) et les sites du tenant (au plus 200)")
    public ReferencesTraiteurVue traiter(ReferencesTraiteurRequete requete) {
        Optional<List<ReferenceTraiteurVue>> types = references.valeurs(requete.locataire(), ReferencesTraiteur.ROLE_TYPES);
        Optional<List<ReferenceTraiteurVue>> unites = references.valeurs(requete.locataire(), ReferencesTraiteur.ROLE_UNITES);
        List<String> manquants = new ArrayList<>();
        if (types.isEmpty()) {
            manquants.add(ReferencesTraiteur.ROLE_TYPES);
        }
        if (unites.isEmpty()) {
            manquants.add(ReferencesTraiteur.ROLE_UNITES);
        }
        List<SiteTraiteurVue> ouverts = sites.sites(requete.locataire()).stream().filter(SiteTraiteurVue::estOuvert)
                .filter(this::estDansLaPortee).toList();
        Optional<ParametresTraiteurVue> lus = parametres.parametres(requete.locataire());
        return new ReferencesTraiteurVue(types.orElseGet(List::of), unites.orElseGet(List::of), ouverts,
                lus.map(ParametresTraiteurVue::delaiMinimalHeures).orElse(DelaiMinimal.PAR_DEFAUT),
                lus.map(ParametresTraiteurVue::avisCourrielResident).orElse(false), manquants);
    }

    private boolean estDansLaPortee(SiteTraiteurVue site) {
        String id = site.id().toString();
        return portee.autorise(PermissionTraiteur.DEMANDER.code(), id) || portee.autorise(PermissionTraiteur.LIRE.code(), id);
    }
}
