package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesControleVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Références de l'écran du contrôle des prix facturés (maquette 17) : le périmètre de l'utilisateur, les fournisseurs qui ont des
 * factures (le sien seul pour un fournisseur rattaché), les sites de la portée (aucun pour un fournisseur), la semaine en cours et
 * les paramètres de contrôle du tenant.
 */
public class ReferencesControleGestionnaire {

    private final ControlePrixLecture lecture;
    private final SitesFinance sites;
    private final PorteeControle portee;
    private final Horloge horloge;

    public ReferencesControleGestionnaire(ControlePrixLecture lecture, SitesFinance sites, PorteeControle portee, Horloge horloge) {
        this.lecture = lecture;
        this.sites = sites;
        this.portee = portee;
        this.horloge = horloge;
    }

    @ReferentielBorne
    public ReferencesControleVue traiter(ReferencesControleRequete requete) {
        PerimetreControle perimetre = portee.perimetre(PermissionControlePrix.LIRE);
        List<FournisseurFactureVue> fournisseurs = lecture.fournisseurs(requete.locataire()).stream()
                .filter(fournisseur -> !(perimetre instanceof PerimetreControle.DuFournisseur sien)
                        || sien.fournisseur().equals(new FournisseurId(fournisseur.id()))).toList();
        List<SiteFinanceVue> lisibles = perimetre.nature() == PerimetreControle.Nature.FOURNISSEUR ? List.of()
                : sites.sites(requete.locataire()).stream()
                .filter(site -> !(perimetre instanceof PerimetreControle.DesSites desSites) || desSites.sites().contains(new SiteId(site.id())))
                .toList();
        String semaine = SemaineIso.de(LocalDate.ofInstant(horloge.maintenant(), ZoneOffset.UTC)).toString();
        return new ReferencesControleVue(perimetre.nature(), fournisseurs, lisibles, semaine,
                lecture.parametres(requete.locataire()).orElse(ProjectionControle.PAR_DEFAUT));
    }
}
