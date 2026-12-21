package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FournisseurFactureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixVueMappeur;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Doublure en mémoire des ports du contrôle des prix facturés (VF-21), qui tient le même contrat que les adaptateurs PostgreSQL :
 * chaque agrégat est figé à l'écriture, une écriture sur une version dépassée est refusée.
 */
public final class ControlePrixMemoire implements FactureRepository, DemandeAjustementRepository, NumerosDemandeRepository,
        ParametresControleRepository, ControlePrixLecture {

    private final Map<FactureId, FactureFournisseur> factures = new LinkedHashMap<>();
    private final Map<DemandeId, DemandeAjustement> demandes = new LinkedHashMap<>();
    private final Map<String, Integer> compteurs = new HashMap<>();
    private final Map<LocataireId, ParametresControle> parametres = new HashMap<>();

    @Override
    public void ajouter(FactureFournisseur facture) {
        boolean estDoublon = factures.values().stream().anyMatch(autre -> autre.locataire().equals(facture.locataire())
                && autre.entete().fournisseur().equals(facture.entete().fournisseur())
                && autre.entete().emission().numero().equals(facture.entete().emission().numero()));
        if (estDoublon) {
            throw new NumeroFactureDejaSaisi();
        }
        factures.put(facture.id(), facture);
    }

    @Override
    public Optional<FactureId> numero(LocataireId locataire, FournisseurId fournisseur, NumeroFacture numero) {
        return factures.values().stream().filter(facture -> facture.locataire().equals(locataire)
                && facture.entete().fournisseur().equals(fournisseur) && facture.entete().emission().numero().equals(numero))
                .map(FactureFournisseur::id).findFirst();
    }

    /** Toutes les factures inscrites, tous tenants confondus, pour les doublures qui les relisent (budgets, VF-22). */
    public List<FactureFournisseur> factures() {
        return List.copyOf(factures.values());
    }

    @Override
    public Optional<FactureFournisseur> charger(LocataireId locataire, FactureId facture) {
        return Optional.ofNullable(factures.get(facture)).filter(trouvee -> trouvee.locataire().equals(locataire));
    }

    @Override
    public List<FactureFournisseur> deLaSemaine(LocataireId locataire, FiltreFactures filtre) {
        return factures.values().stream().filter(facture -> facture.locataire().equals(locataire))
                .filter(facture -> !facture.entete().emission().date().isBefore(filtre.semaine().du())
                        && !facture.entete().emission().date().isAfter(filtre.semaine().au()))
                .filter(facture -> filtre.fournisseur().map(facture.entete().fournisseur()::equals).orElse(true))
                .filter(facture -> filtre.sites().map(sites -> sites.contains(facture.entete().site())).orElse(true))
                .sorted(Comparator.comparing((FactureFournisseur facture) -> facture.entete().emission().date())
                        .thenComparing(facture -> facture.entete().fournisseurNom())
                        .thenComparing(facture -> facture.entete().emission().numero().valeur()))
                .limit(filtre.limite()).toList();
    }

    @Override
    public List<FactureFournisseur> dansLaPeriode(LocataireId locataire, FiltrePeriodeFactures filtre) {
        return factures.values().stream().filter(facture -> facture.locataire().equals(locataire))
                .filter(facture -> filtre.retient(facture.entete().emission().date(), facture.entete().site()))
                .sorted(Comparator.comparing((FactureFournisseur facture) -> facture.entete().emission().date())
                        .thenComparing(facture -> facture.entete().fournisseurNom())
                        .thenComparing(facture -> facture.entete().emission().numero().valeur()))
                .limit(filtre.limite()).toList();
    }

    @Override
    public void ajouter(DemandeAjustement demande) {
        Set<DenreeId> enCours = denreesDemandees(demande.locataire(), demande.entete().origine().facture());
        if (demande.contenu().lignes().stream().map(LigneAjustement::denree).anyMatch(enCours::contains)) {
            throw new LigneDejaDemandee();
        }
        demandes.put(demande.id(), copie(demande));
    }

    @Override
    public Optional<DemandeAjustement> charger(LocataireId locataire, DemandeId demande) {
        return Optional.ofNullable(demandes.get(demande)).filter(trouvee -> trouvee.locataire().equals(locataire)).map(ControlePrixMemoire::copie);
    }

    @Override
    public void enregistrer(DemandeAjustement demande, VersionAgregat versionLue) {
        DemandeAjustement enregistree = demandes.get(demande.id());
        if (!enregistree.revision().version().equals(versionLue)) {
            throw enregistree.revision().concurrente();
        }
        demandes.put(demande.id(), copie(demande));
    }

    @Override
    public Set<DenreeId> denreesDemandees(LocataireId locataire, FactureId facture) {
        return enCours(locataire, demande -> demande.entete().origine().facture().equals(facture))
                .flatMap(demande -> demande.contenu().lignes().stream().map(LigneAjustement::denree)).collect(Collectors.toSet());
    }

    @Override
    public int prochain(LocataireId locataire, NatureAjustement nature, int annee) {
        return compteurs.merge(locataire + "/" + nature + "/" + annee, 1, Integer::sum);
    }

    @Override
    public Optional<ParametresControle> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ControlePrixMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresControle nouveaux, VersionAgregat versionLue) {
        VersionAgregat courante = Optional.ofNullable(parametres.get(nouveaux.locataire())).map(enregistres -> enregistres.revision().version())
                .orElse(VersionAgregat.INITIALE);
        if (!courante.equals(versionLue)) {
            throw parametres.get(nouveaux.locataire()).revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    @Override
    public List<LigneDemandeeVue> lignesDemandees(LocataireId locataire, Set<FactureId> facturesLues) {
        return enCours(locataire, demande -> facturesLues.contains(demande.entete().origine().facture()))
                .flatMap(demande -> demande.contenu().lignes().stream().map(ligne -> new LigneDemandeeVue(
                        demande.entete().origine().facture().valeur(), ligne.denree().valeur(), demande.id().valeur(),
                        demande.entete().numero().valeur(), demande.entete().nature(), demande.etat()))).toList();
    }

    @Override
    public Page<DemandeVue> demandes(LocataireId locataire, CriteresDemandes criteres, Pagination pagination) {
        List<DemandeVue> retenues = demandes.values().stream().filter(demande -> demande.locataire().equals(locataire))
                .filter(demande -> criteres.etat().map(demande.etat()::equals).orElse(true))
                .filter(demande -> criteres.fournisseur().map(demande.entete().origine().fournisseur()::equals).orElse(true))
                .filter(demande -> criteres.sites().map(sites -> sites.contains(demande.entete().origine().site())).orElse(true))
                .filter(demande -> !criteres.sansBrouillons() || demande.etat() != EtatAjustement.BROUILLON)
                .sorted(Comparator.comparing((DemandeAjustement demande) -> demande.contenu().preparation().le()).reversed()
                        .thenComparing(demande -> demande.entete().numero().valeur()))
                .map(demande -> ControlePrixVueMappeur.demande(demande, facture(demande), demande.montant())).toList();
        int debut = Math.min(pagination.decalage(), retenues.size());
        return new Page<>(retenues.subList(debut, Math.min(debut + pagination.taille(), retenues.size())), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public Optional<DemandeDetailVue> demande(LocataireId locataire, DemandeId demande) {
        return charger(locataire, demande).map(trouvee -> ControlePrixVueMappeur.detail(trouvee, facture(trouvee)));
    }

    @Override
    public Optional<ParametresControleVue> parametres(LocataireId locataire) {
        return charger(locataire).map(ControlePrixVueMappeur::parametres);
    }

    @Override
    public List<FournisseurFactureVue> fournisseurs(LocataireId locataire) {
        return factures.values().stream().filter(facture -> facture.locataire().equals(locataire))
                .collect(Collectors.toMap(facture -> facture.entete().fournisseur().valeur(), facture -> facture,
                        (une, autre) -> une.saisie().le().isAfter(autre.saisie().le()) ? une : autre))
                .values().stream().map(facture -> new FournisseurFactureVue(facture.entete().fournisseur().valeur(),
                        facture.entete().fournisseurNom()))
                .sorted(Comparator.comparing(FournisseurFactureVue::nom).thenComparing(FournisseurFactureVue::id)).toList();
    }

    private Stream<DemandeAjustement> enCours(LocataireId locataire, Predicate<DemandeAjustement> critere) {
        return demandes.values().stream().filter(demande -> demande.locataire().equals(locataire)).filter(DemandeAjustement::estEnCours)
                .filter(critere);
    }

    private ControlePrixVueMappeur.Facture facture(DemandeAjustement demande) {
        FactureFournisseur origine = factures.get(demande.entete().origine().facture());
        return new ControlePrixVueMappeur.Facture(origine.entete().emission().numero().valeur(), origine.entete().fournisseurNom());
    }

    private static DemandeAjustement copie(DemandeAjustement demande) {
        return new DemandeAjustement(new DemandeAjustement.Identite(demande.id(), demande.locataire()), demande.entete(), demande.contenu(), demande.suivi());
    }

    private static ParametresControle copie(ParametresControle source) {
        return new ParametresControle(source.locataire(), new ParametresControle.Reglages(source.tolerance(), source.seuil(),
                source.reponseDemandes()), source.revision());
    }
}
