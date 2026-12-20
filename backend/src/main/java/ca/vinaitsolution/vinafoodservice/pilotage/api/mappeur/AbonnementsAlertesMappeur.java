package ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementAlertesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AbonnementsRolesReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.CibleAbonnementReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.MesAbonnementsReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.MesAvisReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.SitePilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande.CibleSaisie;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AbonnementsRolesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AvisAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAbonnementsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAvisVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Conversions des abonnements et des avis d'alertes entre l'API et l'application (VF-50). */
public final class AbonnementsAlertesMappeur {

    private AbonnementsAlertesMappeur() {
    }

    /** Cibles saisies ; une demande ou une liste absente vaut une liste vide, une cible absente une cible sans type. */
    public static List<CibleSaisie> cibles(AbonnementAlertesDemande demande) {
        List<AbonnementAlertesDemande.Cible> cibles = demande == null || demande.cibles() == null ? List.of() : demande.cibles();
        return cibles.stream().map(cible -> Objects.requireNonNullElse(cible, new AbonnementAlertesDemande.Cible(null, null)))
                .map(cible -> new CibleSaisie(Optional.ofNullable(cible.siteId()), Optional.ofNullable(cible.type()))).toList();
    }

    public static MesAbonnementsReponse mesAbonnements(MesAbonnementsVue vue) {
        return new MesAbonnementsReponse(vue.cibles().stream().map(AbonnementsAlertesMappeur::cible).toList(),
                vue.sites().stream().map(site -> new MesAbonnementsReponse.SiteAbonnableReponse(site.id(), site.nom(),
                        site.types().stream().map(Enum::name).toList())).toList());
    }

    public static AbonnementsRolesReponse roles(AbonnementsRolesVue vue) {
        return new AbonnementsRolesReponse(vue.roles().stream().map(role -> new AbonnementsRolesReponse.RoleAbonneReponse(role.role().id(),
                role.role().nom(), role.cibles().stream().map(AbonnementsAlertesMappeur::cible).toList())).toList(),
                vue.sites().stream().map(site -> new SitePilotageReponse(site.id(), site.nom())).toList());
    }

    public static MesAvisReponse avis(MesAvisVue vue) {
        return new MesAvisReponse(new PageReponse<>(vue.page().elements().stream().map(AbonnementsAlertesMappeur::avis).toList(),
                vue.page().page(), vue.page().taille(), vue.page().total(), vue.page().totalPages()), vue.nonLus());
    }

    private static MesAvisReponse.AvisReponse avis(AvisAlerteVue vue) {
        AvisAlerte avis = vue.avis();
        return new MesAvisReponse.AvisReponse(avis.id(), avis.objet().type().name(), avis.objet().site(), vue.nomSite().orElse(null),
                avis.lien(), avis.emisLe(), avis.estLu());
    }

    private static CibleAbonnementReponse cible(CibleAbonnement cible) {
        return new CibleAbonnementReponse(cible.site().orElse(null), cible.type().name());
    }
}
