package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ControlerSemaineRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ControleFactures;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeControle;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleCompletVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleSemaineVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneControleeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ControleTropVaste;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Contrôle hebdomadaire des prix facturés (VF-21, EF-43 ; maquette 17), calculé à la lecture : les factures de la semaine ISO dans la
 * portée de lecture (un fournisseur rattaché ne voit que les siennes, un prestataire que ses sites), chaque ligne comparée au prix de
 * référence à la date de livraison et à la quantité reçue, avec la demande qui la porte déjà. Les indicateurs valent pour toute la
 * semaine filtrée ; les lignes sont paginées. Au-delà de {@value #FACTURES_MAX} factures, le contrôle est refusé (422), jamais tronqué.
 */
public class ControlerSemaineGestionnaire {

    public static final int FACTURES_MAX = CommandesFacturation.COMMANDES_MAX;

    private final FactureRepository factures;
    private final ControleFactures controle;
    private final ProjectionControle projection;
    private final PorteeControle portee;

    public ControlerSemaineGestionnaire(FactureRepository factures, ControleFactures controle, ProjectionControle projection,
                                        PorteeControle portee) {
        this.factures = factures;
        this.controle = controle;
        this.projection = projection;
        this.portee = portee;
    }

    @LectureComposeeBornee(borne = "≤ 300 factures de la semaine filtrée ; réceptions en une lecture, prix une lecture par facture")
    public ControleSemaineVue traiter(ControlerSemaineRequete requete) {
        ControleCompletVue calcule = calculer(requete.locataire(), requete.semaine(), requete.filtre());
        return new ControleSemaineVue(calcule.semaine(), calcule.indicateurs(), page(calcule.lignes(), requete.pagination()));
    }

    /**
     * Contrôle entier de la semaine filtrée, sans pagination (export, VF-41) : même portée, même filtre et même borne que l'écran.
     *
     * @throws ControleTropVaste au-delà de {@value #FACTURES_MAX} factures
     */
    @LectureComposeeBornee(borne = "≤ 300 factures de la semaine filtrée ; réceptions en une lecture, prix une lecture par facture")
    public ControleCompletVue calculer(LocataireId locataire, Optional<String> semaineDemandee, ControlerSemaineRequete.Filtre choisi) {
        PerimetreControle perimetre = portee.perimetre(PermissionControlePrix.LIRE);
        SemaineIso semaine = SemaineIso.lire(semaineDemandee.orElse(null));
        ControleSemaineVue.Semaine bornes = new ControleSemaineVue.Semaine(semaine.toString(), semaine.du(), semaine.au());
        Optional<FiltreFactures> filtre = filtre(perimetre, semaine, choisi);
        List<FactureFournisseur> lues = filtre.map(retenu -> factures.deLaSemaine(locataire, retenu)).orElse(List.of());
        if (lues.size() > FACTURES_MAX) {
            throw new ControleTropVaste();
        }
        ParametresControleVue parametres = projection.parametres(locataire);
        List<ControleFactures.FactureControlee> controlees = controle.controler(locataire, lues,
                new ToleranceEcart(parametres.tolerancePourcentage(), parametres.toleranceMontant()));
        List<LigneControleeVue> lignes = projection.lignes(locataire, controlees, perimetre, parametres.toleranceMontant());
        List<LigneControleeVue> retenues = lignes.stream()
                .filter(ligne -> !choisi.ecartsSeulement() || ligne.controle().statut() != StatutLigneControlee.CONFORME).toList();
        return new ControleCompletVue(bornes, indicateurs(controlees, lignes), retenues);
    }

    private static Optional<FiltreFactures> filtre(PerimetreControle perimetre, SemaineIso semaine, ControlerSemaineRequete.Filtre choisi) {
        Optional<FournisseurId> fournisseur = choisi.fournisseur().map(FournisseurId::new);
        Optional<SiteId> site = choisi.site().map(SiteId::new);
        int limite = FACTURES_MAX + 1;
        return switch (perimetre) {
            case PerimetreControle.ToutLeTenant tenant -> Optional.of(new FiltreFactures(semaine, fournisseur, site.map(Set::of), limite));
            case PerimetreControle.DesSites desSites -> Optional.of(desSites.sites()).map(sites -> site.map(seul -> sites.contains(seul)
                    ? Set.of(seul) : Set.<SiteId>of()).orElse(sites)).filter(sites -> !sites.isEmpty())
                    .map(sites -> new FiltreFactures(semaine, fournisseur, Optional.of(sites), limite));
            case PerimetreControle.DuFournisseur sien -> fournisseur.filter(autre -> !autre.equals(sien.fournisseur())).isPresent()
                    ? Optional.empty() : Optional.of(new FiltreFactures(semaine, Optional.of(sien.fournisseur()), site.map(Set::of), limite));
        };
    }

    private static ControleSemaineVue.Indicateurs indicateurs(List<ControleFactures.FactureControlee> controlees,
                                                              List<LigneControleeVue> lignes) {
        List<LigneControleeVue> enEcart = lignes.stream().filter(ligne -> ligne.controle().statut() == StatutLigneControlee.EN_ECART).toList();
        BigDecimal montant = enEcart.stream().map(ligne -> ligne.controle().ecart().abs())
                .reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
        long controleesAttestees = controlees.stream().filter(controlee -> controlee.reception().estAttestee()).count();
        return new ControleSemaineVue.Indicateurs(controleesAttestees, enEcart.size(), montant);
    }

    private static Page<LigneControleeVue> page(List<LigneControleeVue> lignes, Pagination pagination) {
        int debut = Math.min(pagination.decalage(), lignes.size());
        int fin = Math.min(debut + pagination.taille(), lignes.size());
        return new Page<>(lignes.subList(debut, fin), pagination.page(), pagination.taille(), lignes.size());
    }
}
