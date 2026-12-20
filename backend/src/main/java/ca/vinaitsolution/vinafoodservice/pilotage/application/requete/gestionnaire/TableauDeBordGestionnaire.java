package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.TableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CadreTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ChoixProfil;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DemandeMesure;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.PorteeTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.SourceIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.TableauDeBordValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CompositionPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.IndicateurTableauVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.TableauDeBordPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PerimetreTableau;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Tableau de bord d'un profil (EF-60, ADR 0141, 0180) : indicateurs de la composition du profil des rôles de la personne (VF-52),
 * lisibles par elle sur au moins un site du périmètre, chacun mesuré par sa source sur ses seuls sites lisibles ; un indicateur
 * « annoncé » non lisible (le budget) est rendu indisponible avec le motif {@value #NON_PERMIS}. Une source qui échoue rend son indicateur indisponible,
 * annoncé avec son motif, sans éteindre les autres. Toutes les sources sont lues dans une seule transaction en lecture seule (VF-34b,
 * ADR 0163).
 */
public class TableauDeBordGestionnaire {

    public static final String INDISPONIBLE = "pilotage.indicateur.indisponible";
    /** Indicateur composé pour la personne qui n'en a pas la lecture sur les sites du cadre (VF-52). */
    public static final String NON_PERMIS = "pilotage.indicateur.non-permis";

    private final LecturesTableau lectures;
    private final PorteeTableau portee;
    private final Map<IndicateurPilotage, SourceIndicateur> sources;
    private final Horloge horloge;

    public TableauDeBordGestionnaire(LecturesTableau lectures, PorteeTableau portee, Map<IndicateurPilotage, SourceIndicateur> sources,
                                     Horloge horloge) {
        this.lectures = Objects.requireNonNull(lectures, "lectures");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.sources = Map.copyOf(sources);
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 10 indicateurs, chacun sous les bornes de sa source (rapport : ≤ 20 000 agrégats)")
    public TableauDeBordPilotageVue traiter(TableauDeBordRequete requete) {
        return lectures.lecture().lire(() -> composer(requete));
    }

    private TableauDeBordPilotageVue composer(TableauDeBordRequete requete) {
        LocalDate aujourdhui = horloge.aujourdhui();
        List<SitePilotageVue> sites = lectures.sites().sites(requete.locataire());
        CompositionPilotageVue composition = lectures.composition().composition(requete.locataire(), requete.acteur());
        List<IndicateurPilotage> retenus = IndicateurPilotage.retenus(composition.indicateurs());
        Map<IndicateurPilotage, List<SitePilotageVue>> lisibles = portee.lisibles(retenus, sites);
        List<ProfilTableau> offerts = ProfilTableau.offerts(portee.acces(!lisibles.isEmpty(), sites));
        if (offerts.isEmpty()) {
            return TableauDeBordPilotageVue.vide(aujourdhui, composition.profil());
        }
        ProfilTableau profil = TableauDeBordValidation.profil(requete.profil(), offerts);
        return composer(requete, new CadreTableau(new ChoixProfil(profil, offerts, aujourdhui), composition.profil(), retenus), sites,
                duProfil(profil, lisibles));
    }

    private Map<IndicateurPilotage, List<SitePilotageVue>> duProfil(ProfilTableau profil,
                                                                   Map<IndicateurPilotage, List<SitePilotageVue>> lisibles) {
        if (profil.perimetre() != PerimetreTableau.TENANT) {
            return lisibles;
        }
        Map<IndicateurPilotage, List<SitePilotageVue>> consolides = new LinkedHashMap<>(lisibles);
        consolides.keySet().removeIf(indicateur -> !portee.litToutLeTenant(indicateur));
        return consolides;
    }

    private TableauDeBordPilotageVue composer(TableauDeBordRequete requete, CadreTableau cadre, List<SitePilotageVue> sites,
                                              Map<IndicateurPilotage, List<SitePilotageVue>> lisibles) {
        ChoixProfil choix = cadre.choix();
        Set<UUID> lus = lisibles.values().stream().flatMap(List::stream).map(SitePilotageVue::id).collect(Collectors.toSet());
        List<SitePilotageVue> union = sites.stream().filter(site -> lus.contains(site.id())).toList();
        Optional<UUID> site = TableauDeBordValidation.site(choix.profil(), requete.site(), union);
        List<IndicateurTableauVue> indicateurs = cadre.retenus().stream().flatMap(indicateur -> indicateur(requete.locataire(), choix,
                indicateur, lisibles.getOrDefault(indicateur, List.of()).stream().map(SitePilotageVue::id)
                        .filter(id -> site.map(id::equals).orElse(true)).collect(Collectors.toSet())).stream()).toList();
        return new TableauDeBordPilotageVue(Optional.of(choix.profil()), choix.offerts(), new TableauDeBordPilotageVue.Cadrage(
                choix.profil().periode(choix.aujourdhui()), choix.profil().periodeComparee(choix.aujourdhui()), site), union,
                indicateurs, cadre.composition());
    }

    /**
     * L'indicateur mesuré sur ses sites comptés ; sans site compté, annoncé indisponible s'il s'annonce sans lecture (motif
     * {@value #NON_PERMIS}), sinon absent.
     */
    private Optional<IndicateurTableauVue> indicateur(LocataireId locataire, ChoixProfil choix, IndicateurPilotage indicateur,
                                                      Set<UUID> sites) {
        IndicateurTableauVue.Bornes bornes = bornes(indicateur, choix, sites.size());
        if (sites.isEmpty()) {
            return indicateur.estAnnonceSansLecture()
                    ? Optional.of(new IndicateurTableauVue(indicateur, bornes, Optional.empty(), Optional.of(NON_PERMIS)))
                    : Optional.empty();
        }
        try {
            return Optional.of(new IndicateurTableauVue(indicateur, bornes, Optional.of(sources.get(indicateur).mesurer(
                    new DemandeMesure(locataire, sites, choix.profil(), choix.aujourdhui()))), Optional.empty()));
        } catch (RuntimeException echec) {
            return Optional.of(new IndicateurTableauVue(indicateur, bornes, Optional.empty(), Optional.of(motif(echec))));
        }
    }

    private static IndicateurTableauVue.Bornes bornes(IndicateurPilotage indicateur, ChoixProfil choix, int nombreSites) {
        if (!indicateur.horizon().estComparable()) {
            return new IndicateurTableauVue.Bornes(new Periode(choix.aujourdhui(), choix.aujourdhui()), Optional.empty(), nombreSites);
        }
        return new IndicateurTableauVue.Bornes(choix.profil().periode(choix.aujourdhui()),
                choix.profil().periodeComparee(choix.aujourdhui()), nombreSites);
    }

    /** Code stable d'une règle métier (ex. rapport trop vaste) ; tout autre échec reste opaque. */
    private static String motif(RuntimeException echec) {
        return echec instanceof ExceptionMetier metier ? metier.code() : INDISPONIBLE;
    }
}
