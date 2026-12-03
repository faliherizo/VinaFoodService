package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.CalculerPrefacturesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TaxeVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.service.CalculPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.EntetePrefacture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Taux;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.TenantFacture;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcule les préfactures d'une période (MT-10 c, règle 3) : un brouillon par tenant actif doté d'une offre, recalculé s'il existe ;
 * une préfacture validée n'est jamais touchée. Rend le nombre de préfactures calculées.
 */
public class CalculerPrefacturesGestionnaire {

    private static final int TAILLE_LOT = Pagination.TAILLE_MAXIMALE;

    private final Sources sources;
    private final TaxeLecture taxes;
    private final PrefactureRepository prefactures;
    private final GenerateurIdentifiant generateur;

    public CalculerPrefacturesGestionnaire(Sources sources, TaxeLecture taxes, PrefactureRepository prefactures,
                                           GenerateurIdentifiant generateur) {
        this.sources = sources;
        this.taxes = taxes;
        this.prefactures = prefactures;
        this.generateur = generateur;
    }

    public int traiter(CalculerPrefacturesCommande commande) {
        Periode periode = Periode.saisie(commande.periode());
        List<TaxeAppliquee> actives = taxes.toutes().stream().filter(TaxeVue::estActive)
                .sorted(Comparator.comparingInt(TaxeVue::ordre).thenComparing(TaxeVue::code))
                .map(taxe -> new TaxeAppliquee(taxe.code(), taxe.libelle(), new Taux(taxe.taux()))).toList();
        int calculees = 0;
        Page<LocataireVue> lot;
        int rang = 1;
        do {
            lot = sources.locataires().lister(new Pagination(rang++, TAILLE_LOT));
            calculees += (int) lot.elements().stream().filter(LocataireVue::estActif).filter(vue -> calculer(vue, periode, actives)).count();
        } while (lot.page() < lot.totalPages());
        return calculees;
    }

    private boolean calculer(LocataireVue vue, Periode periode, List<TaxeAppliquee> actives) {
        LocataireId locataire = new LocataireId(vue.id());
        Optional<ModulesLocataire> acces = sources.modules().charger(locataire);
        Optional<Offre> offre = acces.flatMap(ModulesLocataire::offre).flatMap(sources.offres()::charger);
        Optional<Prefacture> existante = prefactures.chargerPour(locataire, periode);
        if (offre.isEmpty() || existante.filter(Prefacture::estValidee).isPresent()) {
            return false;
        }
        Set<CodeModule> modulesActifs = offre.get().definition().composition().optionnels().stream()
                .filter(module -> acces.orElseThrow().estActif(module)).collect(Collectors.toSet());
        DetailPrefacture detail = CalculPrefacture.calculer(new CalculPrefacture.Releve(offre.get(),
                sources.licences().actives(locataire), modulesActifs), actives);
        existante.ifPresent(brouillon -> brouillon.recalculer(detail));
        prefactures.enregistrer(existante.orElseGet(() -> Prefacture.brouillon(new EntetePrefacture(new PrefactureId(generateur.nouveau()),
                periode, new TenantFacture(vue.id(), vue.code(), vue.nom())), detail)));
        return true;
    }

    /** Sources de l'utilisation relevée : registre des tenants, accès fonctionnel, offres, licences actives. */
    public record Sources(LocataireLecture locataires, ModulesLocataireRepository modules, OffreRepository offres,
                          LicencesActives licences) {
    }
}
