package ca.vinaitsolution.vinafoodservice.pilotage.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.AttributionVariationReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.EvolutionCoutsDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.EvolutionReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ExplicationReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ExportAnomaliesDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.LigneRapportReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.PeriodeReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.PointEvolutionReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.RapportCoutsDemande;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.RapportCoutsReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.ReferencesPilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.SitePilotageReponse;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.EvolutionCoutsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ParametresRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExplicationVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PointEvolutionVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ReferencesPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/** Conversions entre l'API du pilotage et ses requêtes et vues. */
public final class PilotageMappeur {

    private PilotageMappeur() {
    }

    /** Langue des libellés et des exports : en-CA pour l'anglais, fr-CA (référence) sinon. */
    public static String langue(Locale locale) {
        return Locale.ENGLISH.getLanguage().equals(locale.getLanguage()) ? "en-CA" : "fr-CA";
    }

    /** Export CSV des anomalies (VF-83) : les filtres de l'écran, un filtre absent valant « tous », et la langue des en-têtes. */
    public static ExporterAnomaliesRequete exportAnomalies(LocataireId locataire, ExportAnomaliesDemande demande, Locale locale) {
        return new ExporterAnomaliesRequete(locataire, new AnomaliesRequete.Filtres(Optional.ofNullable(demande.siteId()),
                Optional.ofNullable(demande.type()), Optional.ofNullable(demande.etat()), Optional.ofNullable(demande.depuis())),
                langue(locale));
    }

    public static ParametresRapportRequete parametres(RapportCoutsDemande demande) {
        return new ParametresRapportRequete(Optional.ofNullable(demande.rapport()), Optional.ofNullable(demande.periodicite()),
                new ParametresRapportRequete.Periodes(Optional.ofNullable(demande.periodeA()), Optional.ofNullable(demande.periodeB())),
                Optional.ofNullable(demande.axe()), Optional.ofNullable(demande.siteId()));
    }

    public static Pagination pagination(RapportCoutsDemande demande) {
        return new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
    }

    public static EvolutionCoutsRequete evolution(LocataireId locataire, EvolutionCoutsDemande demande) {
        return new EvolutionCoutsRequete(locataire, new EvolutionCoutsRequete.Serie(Optional.ofNullable(demande.rapport()),
                Optional.ofNullable(demande.periodicite())), Optional.ofNullable(demande.jusquAu()),
                demande.nombre() == null ? OptionalInt.empty() : OptionalInt.of(demande.nombre()), Optional.ofNullable(demande.siteId()));
    }

    public static RapportCoutsReponse rapport(RapportCoutsVue vue) {
        return new RapportCoutsReponse(vue.cadre().rapport().name(), vue.cadre().periodicite().name(), vue.cadre().axe().name(),
                periode(vue.cadre().periodes().a()), vue.cadre().periodes().b().map(PilotageMappeur::periode).orElse(null),
                ligne(vue.total()), new PageReponse<>(vue.lignes().elements().stream().map(PilotageMappeur::ligne).toList(),
                vue.lignes().page(), vue.lignes().taille(), vue.lignes().total(), vue.lignes().totalPages()), explication(vue.explication()));
    }

    public static EvolutionReponse evolution(EvolutionVue vue) {
        return new EvolutionReponse(vue.rapport().name(), vue.periodicite().name(), vue.points().stream().map(PilotageMappeur::point)
                .toList());
    }

    public static ReferencesPilotageReponse references(ReferencesPilotageVue vue) {
        return new ReferencesPilotageReponse(vue.sites().stream().map(site -> new SitePilotageReponse(site.id(), site.nom())).toList(),
                vue.organisationEntiere(), Arrays.stream(TypeRapport.values()).map(Enum::name).toList(),
                Arrays.stream(Periodicite.values()).map(Enum::name).toList(), vue.axes().stream().map(Enum::name).toList(),
                axesParRapport(vue));
    }

    /** Axes ouverts à l'utilisateur que chaque rapport admet (VF-51), dans l'ordre des axes ouverts. */
    private static Map<String, List<String>> axesParRapport(ReferencesPilotageVue vue) {
        Map<String, List<String>> parRapport = new LinkedHashMap<>();
        Arrays.stream(TypeRapport.values()).forEach(rapport -> parRapport.put(rapport.name(),
                vue.axes().stream().filter(rapport::admet).map(Enum::name).toList()));
        return parRapport;
    }

    static LigneRapportReponse ligne(LigneRapportVue vue) {
        LigneRapport ligne = vue.valeurs();
        Optional<LigneRapport.Valeurs> b = ligne.b();
        return new LigneRapportReponse(vue.cle().orElse(null), vue.libelle().orElse(null), ligne.a().montant(),
                b.map(LigneRapport.Valeurs::montant).orElse(null), ligne.ecart().map(LigneRapport.Ecart::montant).orElse(null),
                ligne.ecart().flatMap(LigneRapport.Ecart::pourcentage).orElse(null), ligne.a().quantite(),
                b.map(LigneRapport.Valeurs::quantite).orElse(null), ligne.a().coutUnitaire().orElse(null),
                b.flatMap(LigneRapport.Valeurs::coutUnitaire).orElse(null), vue.ecartMoyenne().orElse(null), ligne.a().estPartiel(),
                b.map(LigneRapport.Valeurs::estPartiel).orElse(false), ligne.attribution()
                .map(attribution -> new AttributionVariationReponse(attribution.prix(), attribution.ingredients(), attribution.recettes()))
                .orElse(null));
    }

    private static PeriodeReponse periode(Periode periode) {
        return new PeriodeReponse(periode.debut(), periode.fin());
    }

    private static ExplicationReponse explication(ExplicationVue vue) {
        return new ExplicationReponse(vue.methode(), vue.referenceA(), vue.referenceB().orElse(null), vue.lacunes().metsNonChiffres(),
                vue.lacunes().pertesNonValorisees(), vue.lacunes().repasExclus(), vue.lacunes().joursPresencesPrevues(), vue.tranches());
    }

    private static PointEvolutionReponse point(PointEvolutionVue vue) {
        BigDecimal unitaire = vue.valeurs().coutUnitaire().orElse(null);
        return new PointEvolutionReponse(vue.periode().debut(), vue.periode().fin(), vue.valeurs().montant(), vue.valeurs().quantite(),
                unitaire, vue.valeurs().estPartiel());
    }
}
