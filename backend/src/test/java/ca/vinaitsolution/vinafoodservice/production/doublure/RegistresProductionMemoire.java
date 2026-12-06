package ca.vinaitsolution.vinafoodservice.production.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.port.JourneeLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.ParametresProductionLecture;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.PerteRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure en mémoire des ports d'écriture et de lecture du module production : mêmes règles que PostgreSQL (une production par
 * repas et par mets, une correction par perte, écriture des paramètres sur la version lue), vérifiées par les suites de contrat.
 */
public class RegistresProductionMemoire implements ProductionRepository, SurplusRepository, PerteRepository,
        ParametresProductionRepository, JourneeLecture, RegistresLecture, ParametresProductionLecture {

    private final List<Production> productions = new ArrayList<>();
    private final List<Surplus> surplus = new ArrayList<>();
    private final List<Perte> pertes = new ArrayList<>();
    private final Map<LocataireId, ParametresProduction> parametres = new HashMap<>();

    @Override
    public List<Production> duJour(LocataireId locataire, SiteId site, LocalDate jour) {
        return productions.stream().filter(production -> production.locataire().equals(locataire)
                        && production.mets().repas().site().equals(site) && production.mets().repas().jour().equals(jour))
                .sorted(Comparator.comparing((Production production) -> production.mets().nom())).toList();
    }

    @Override
    public void enregistrer(Production production) {
        Optional<Production> existante = productions.stream().filter(courante -> courante.locataire().equals(production.locataire())
                && courante.mets().repas().equals(production.mets().repas())
                && courante.mets().recette().equals(production.mets().recette())).findFirst();
        existante.ifPresent(productions::remove);
        ProductionId id = existante.map(Production::id).orElse(production.id());
        productions.add(new Production(id, production.locataire(), production.mets(), production.quantites(), production.motifEcart(),
                production.saisie()));
    }

    @Override
    public void ajouter(Surplus nouveau) {
        surplus.add(nouveau);
    }

    @Override
    public Optional<Perte> parId(LocataireId locataire, PerteId id) {
        return pertes.stream().filter(perte -> perte.locataire().equals(locataire) && perte.id().equals(id)).findFirst();
    }

    @Override
    public boolean estCorrigee(LocataireId locataire, PerteId id) {
        return pertes.stream().anyMatch(perte -> perte.locataire().equals(locataire)
                && perte.correction().map(Perte.Correction::corrigee).filter(id::equals).isPresent());
    }

    @Override
    public void ajouter(Perte perte) {
        boolean dejaCorrigee = perte.correction().map(correction -> estCorrigee(perte.locataire(), correction.corrigee())).orElse(false);
        if (dejaCorrigee) {
            throw new PerteDejaCorrigee();
        }
        pertes.add(perte);
    }

    @Override
    public Optional<ParametresProduction> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(RegistresProductionMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresProduction nouveaux, VersionAgregat versionLue) {
        ParametresProduction courants = parametres.getOrDefault(nouveaux.locataire(), ParametresProduction.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    @Override
    public List<ProductionVue> productions(LocataireId locataire, SiteId site, LocalDate jour) {
        return duJour(locataire, site, jour).stream().map(RegistresProductionMemoire::vue).toList();
    }

    @Override
    public Page<SurplusVue> surplus(LocataireId locataire, SiteId site, LocalDate jour, Pagination pagination) {
        List<SurplusVue> utilisables = surplus.stream().filter(courant -> courant.locataire().equals(locataire)
                        && courant.mets().repas().site().equals(site) && !courant.mets().repas().jour().isAfter(jour)
                        && !courant.conservation().utiliserAuPlusTard().isBefore(jour))
                .sorted(Comparator.comparing((Surplus courant) -> courant.conservation().utiliserAuPlusTard()))
                .map(RegistresProductionMemoire::vue).toList();
        return page(utilisables, pagination);
    }

    @Override
    public Page<PerteVue> pertes(LocataireId locataire, CriteresPertes criteres, Pagination pagination) {
        List<PerteVue> enVigueur = pertes.stream().filter(perte -> perte.locataire().equals(locataire)
                        && perte.constat().site().equals(criteres.site()) && !perte.constat().jour().isBefore(criteres.du())
                        && !perte.constat().jour().isAfter(criteres.au()) && !estCorrigee(locataire, perte.id()))
                .sorted(Comparator.comparing((Perte perte) -> perte.saisie().le()).reversed())
                .map(RegistresProductionMemoire::vue).toList();
        return page(enVigueur, pagination);
    }

    @Override
    public Optional<ParametresProductionVue> parametres(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(courants -> new ParametresProductionVue(
                courants.reglage().seuil().pourcentage(), courants.reglage().conservation().jours(),
                courants.revision().version().numero()));
    }

    private static <T> Page<T> page(List<T> elements, Pagination pagination) {
        int debut = Math.min(elements.size(), (pagination.page() - 1) * pagination.taille());
        int fin = Math.min(elements.size(), debut + pagination.taille());
        return new Page<>(elements.subList(debut, fin), pagination.page(), pagination.taille(), elements.size());
    }

    private static ParametresProduction copie(ParametresProduction source) {
        return new ParametresProduction(source.locataire(), source.reglage(), source.revision());
    }

    private static ProductionVue vue(Production production) {
        QuantitesProduction quantites = production.quantites();
        return new ProductionVue(production.id().valeur(), production.mets().repas().type().valeur(), production.mets().recette().valeur(),
                production.mets().nom(), new ProductionVue.Quantites(quantites.planifiee().valeur(),
                quantites.produite().map(Quantite::valeur), quantites.servie().map(Quantite::valeur), quantites.ecartPourcentage(),
                quantites.etat().name()), production.motifEcart().map(Motif::valeur), production.saisie().par().sujet(),
                production.saisie().le());
    }

    private static SurplusVue vue(Surplus courant) {
        return new SurplusVue(courant.id().valeur(), new SurplusVue.Repas(courant.mets().repas().jour(),
                courant.mets().repas().type().valeur()), new SurplusVue.Mets(courant.mets().recette().valeur(), courant.mets().nom(),
                courant.portions().valeur()), new SurplusVue.Conservation(courant.conservation().utiliserAuPlusTard(),
                courant.conservation().lieu().valeur(), courant.conservation().nomLieu()),
                courant.production().map(ProductionId::valeur), "AUCUN_PROPOSE", courant.saisie().le());
    }

    private static PerteVue vue(Perte perte) {
        Perte.Constat constat = perte.constat();
        Optional<Valorisation> valeur = perte.evaluation().valorisation();
        return new PerteVue(perte.id().valeur(), new PerteVue.Constat(constat.site().valeur(), constat.jour(),
                constat.repas().map(TypeRepasId::valeur), new PerteVue.Objet(constat.objet().nature().name(), constat.objet().id(),
                constat.objet().nom()), constat.quantite().valeur(), constat.objet().unite().map(UniteId::valeur)),
                new PerteVue.Classement(perte.classement().categorie().valeur(), perte.classement().cause().valeur(),
                        perte.classement().lieu().map(LieuId::valeur), perte.classement().commentaire().map(Commentaire::valeur)),
                new PerteVue.Evaluation(valeur.map(Valorisation::montant), valeur.map(Valorisation::estPartielle).orElse(false),
                        perte.evaluation().depassementConfirme()),
                perte.correction().map(correction -> new PerteVue.Correction(correction.corrigee().valeur(), correction.motif().valeur())),
                perte.saisie().le());
    }
}
