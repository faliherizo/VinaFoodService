package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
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
import java.util.Objects;

/**
 * Références de l'écran du contrôle des prix facturés (maquette 17) : le périmètre de l'utilisateur, les fournisseurs qui ont des
 * factures (le sien seul pour un fournisseur rattaché), les sites de la portée (aucun pour un fournisseur), la semaine en cours et
 * les paramètres de contrôle du tenant, et sa devise de tenue, proposée à la saisie d'une facture (ADR 0172, 0209).
 */
public class ReferencesControleGestionnaire {

    private final ControlePrixLecture lecture;
    private final SitesFinance sites;
    private final PorteeControle portee;
    private final Contexte contexte;

    /**
     * Horloge (semaine en cours) et devise de tenue du tenant. Classe et non record : les accesseurs d'un record sont publics, et une
     * lecture publique d'un gestionnaire de requête doit être bornée (ADR 0050).
     */
    public static final class Contexte {

        private final Horloge horloge;
        private final DeviseTenue tenue;

        public Contexte(Horloge horloge, DeviseTenue tenue) {
            this.horloge = Objects.requireNonNull(horloge, "horloge");
            this.tenue = Objects.requireNonNull(tenue, "tenue");
        }
    }

    public ReferencesControleGestionnaire(ControlePrixLecture lecture, SitesFinance sites, PorteeControle portee, Contexte contexte) {
        this.lecture = lecture;
        this.sites = sites;
        this.portee = portee;
        this.contexte = contexte;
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
        String semaine = SemaineIso.de(LocalDate.ofInstant(contexte.horloge.maintenant(), ZoneOffset.UTC)).toString();
        return new ReferencesControleVue(perimetre.nature(), fournisseurs, lisibles, semaine,
                lecture.parametres(requete.locataire()).orElse(ProjectionControle.PAR_DEFAUT), contexte.tenue.de(requete.locataire()).code());
    }
}
