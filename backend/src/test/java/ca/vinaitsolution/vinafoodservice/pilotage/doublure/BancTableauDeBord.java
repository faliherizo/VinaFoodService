package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.TableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteeTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceBudgetIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCommandes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceCouts;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceDecompte;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceDenreesASurveiller;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceValeurInventaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CommandesSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CompositionPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Banc des tableaux de bord : le banc des rapports (production, coûts, horloge au 5 décembre 2026), deux sites, une composition
 * réglable, des permissions réglables par site (absente : non détenue ; vide : tout le tenant) et des lectures fixées par site.
 */
public final class BancTableauDeBord {

    public final BancPilotage rapports = new BancPilotage();
    public final LectureUniqueDirecte lecture = new LectureUniqueDirecte();
    public static final Acteur PERSONNE = new Acteur("chef-1");

    /** Composition par défaut du logiciel : tous les indicateurs sauf ceux qui s'annoncent sans lecture (le budget, VF-52). */
    public final List<String> composition = new ArrayList<>(Arrays.stream(IndicateurPilotage.values())
            .filter(indicateur -> !indicateur.estAnnonceSansLecture()).map(Enum::name).toList());
    /** Nom du profil du tenant qui donne la composition (vide : composition par défaut). */
    public Optional<String> profilComposition = Optional.empty();
    public final List<BudgetSitePilotageVue> budgets = new ArrayList<>();
    public final Map<String, Optional<Set<UUID>>> permissions = new HashMap<>();
    public final List<EtatInventairePilotageVue> inventaires = new ArrayList<>();
    public final List<CommandesSitePilotageVue> commandes = new ArrayList<>();
    public final List<DecompteSitePilotageVue> cycles = new ArrayList<>();
    public final List<DecompteSitePilotageVue> presences = new ArrayList<>();
    public final Map<IndicateurPilotage, SourceIndicateur> remplacees = new EnumMap<>(IndicateurPilotage.class);

    /** Toutes les permissions des indicateurs, sur le tenant entier. */
    public BancTableauDeBord toutLeTenant() {
        Arrays.stream(IndicateurPilotage.values()).flatMap(indicateur -> indicateur.permissions().stream())
                .forEach(permission -> permissions.put(permission, Optional.empty()));
        return this;
    }

    public void limiter(String permission, UUID... sites) {
        permissions.put(permission, Optional.of(Set.of(sites)));
    }

    public TableauDeBordGestionnaire gestionnaire() {
        PorteeUtilisateur portee = permission -> permissions.getOrDefault(permission, Optional.of(Set.of()));
        return new TableauDeBordGestionnaire(new LecturesTableau(locataire -> List.of(
                new SitePilotageVue(rapports.camp, "Camp Lac-Vert"), new SitePilotageVue(rapports.cafeteria, "Cafétéria Centre-Nord")),
                (locataire, acteur) -> new CompositionPilotageVue(acteur.equals(PERSONNE) ? profilComposition : Optional.empty(),
                        composition), lecture), new PorteeTableau(portee), sources(), rapports.horloge);
    }

    private Map<IndicateurPilotage, SourceIndicateur> sources() {
        Map<IndicateurPilotage, SourceIndicateur> sources = new EnumMap<>(IndicateurPilotage.class);
        sources.put(IndicateurPilotage.COUTS_SERVIS, new SourceCouts(rapports.calcul(), TypeRapport.SERVI));
        sources.put(IndicateurPilotage.PERTES, new SourceCouts(rapports.calcul(), TypeRapport.PERTES));
        sources.put(IndicateurPilotage.PRESENCES_PREVUES, SourceDecompte.presencesDuJour((locataire, sites, jour) -> duSite(presences,
                sites)));
        sources.put(IndicateurPilotage.CYCLES_EN_VALIDATION, SourceDecompte.cyclesEnValidation((locataire, sites) -> duSite(cycles, sites)));
        sources.put(IndicateurPilotage.COMMANDES_A_VALIDER, SourceCommandes.aValider((locataire, sites, jour) -> commandes.stream()
                .filter(site -> sites.contains(site.siteId())).toList()));
        sources.put(IndicateurPilotage.COMMANDES_ENVOYEES, SourceCommandes.envoyees((locataire, sites, jour) -> commandes.stream()
                .filter(site -> sites.contains(site.siteId())).toList()));
        sources.put(IndicateurPilotage.VALEUR_INVENTAIRE, new SourceValeurInventaire((locataire, sites) -> inventaires.stream()
                .filter(site -> sites.contains(site.siteId())).toList()));
        sources.put(IndicateurPilotage.DENREES_A_SURVEILLER, new SourceDenreesASurveiller((locataire, sites) -> inventaires.stream()
                .filter(site -> sites.contains(site.siteId())).toList()));
        sources.put(IndicateurPilotage.ALERTES, demande -> MesureIndicateur.somme(Map.of(), List.of()));
        sources.put(IndicateurPilotage.BUDGET, new SourceBudgetIndicateur((locataire, sites, jour) -> budgets.stream()
                .filter(budget -> sites.contains(budget.siteId())).toList(), locataire -> "CAD"));
        sources.putAll(remplacees);
        return sources;
    }

    private static List<DecompteSitePilotageVue> duSite(List<DecompteSitePilotageVue> decomptes, Set<UUID> sites) {
        return decomptes.stream().filter(decompte -> sites.contains(decompte.siteId())).toList();
    }

    public static BigDecimal montant(String valeur) {
        return new BigDecimal(valeur);
    }
}
