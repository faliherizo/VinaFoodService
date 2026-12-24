package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ResumeQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Projections d'essai d'un seul tenant : une liste de prix, un contrat, un résumé. Une autre liste, un autre contrat ou un autre
 * tenant ne rendent rien. Chaque appel est retenu (méthode et arguments) pour vérifier ce que la requête a demandé.
 */
final class LectureTarificationFixe implements ListePrixLecture, ContratLecture, ResumeQuarantaine {

    static final ListePrixVue LISTE = new ListePrixVue(UUID.randomUUID(), UUID.randomUUID(), LocalDate.of(2026, 12, 1), Optional.empty(),
            "FICHIER", "EN_EXAMEN", 2, 1, 0, Instant.parse("2026-12-01T14:00:00Z"), 0);
    /** Le site que dessert le contrat d'essai. */
    static final SiteId CAMP = new SiteId(ReferencesTarificationFixes.CAMP.id());
    static final ContratVue CONTRAT = new ContratVue(UUID.randomUUID(), ReferencesTarificationFixes.DISTRIBUTION_NORD.id(), "CA-1", LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31), List.of(CAMP.valeur()), 0, "EN_VIGUEUR", 0);
    static final LignePrixVue LIGNE = new LignePrixVue(1, "DN-1", "4", Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), "APPLIQUEE", List.of(), Optional.empty());
    static final ResumeQuarantaineVue RESUME = new ResumeQuarantaineVue(3, 2, 1);

    private final LocataireId locataire;
    private final List<List<Object>> appels = new ArrayList<>();
    private final List<Desserte> dessertes = new ArrayList<>();

    LectureTarificationFixe(LocataireId locataire) {
        this.locataire = locataire;
        inscrire(locataire, new FournisseurId(CONTRAT.fournisseurId()), CONTRAT.fin(), CAMP);
    }

    /** Ajoute un contrat de ce fournisseur, jusqu'à {@code fin}, qui dessert ce site (contrat de {@code fournisseursDesservant}). */
    void inscrire(LocataireId tenant, FournisseurId fournisseur, LocalDate fin, SiteId site) {
        dessertes.add(new Desserte(tenant, fournisseur, fin, site));
    }

    @Override
    public Page<ListePrixVue> listes(LocataireId tenant, CriteresListesPrix criteres, Pagination pagination) {
        appels.add(List.of("listes", tenant, criteres, pagination));
        return new Page<>(List.of(LISTE), pagination.page(), pagination.taille(), 1);
    }

    @Override
    public Optional<ListePrixVue> liste(LocataireId tenant, ListePrixId liste) {
        return Optional.of(LISTE).filter(vue -> tenant.equals(locataire) && vue.id().equals(liste.valeur()));
    }

    @Override
    public Page<LignePrixVue> lignes(LocataireId tenant, ListePrixId liste, Optional<StatutLigne> statut, Pagination pagination) {
        appels.add(List.of("lignes", tenant, liste, statut, pagination));
        return new Page<>(List.of(LIGNE), pagination.page(), pagination.taille(), 1);
    }

    @Override
    public Page<ContratVue> contrats(LocataireId tenant, CriteresContrats criteres, Pagination pagination) {
        appels.add(List.of("contrats", tenant, criteres, pagination));
        return new Page<>(List.of(CONTRAT), pagination.page(), pagination.taille(), 1);
    }

    @Override
    public Optional<ContratDetailVue> contrat(LocataireId tenant, ContratId contrat, LocalDate aujourdhui) {
        appels.add(List.of("contrat", tenant, contrat, aujourdhui));
        return Optional.of(new ContratDetailVue(CONTRAT, List.of())).filter(vue -> tenant.equals(locataire)
                && vue.contrat().id().equals(contrat.valeur()));
    }

    @Override
    public ResumeQuarantaineVue resume(LocataireId tenant, Optional<Set<FournisseurId>> visibles) {
        appels.add(List.of("resume", tenant, visibles));
        return RESUME;
    }

    @Override
    public Set<FournisseurId> fournisseursDesservant(LocataireId tenant, Set<SiteId> sites, LocalDate aujourdhui) {
        appels.add(List.of("desservant", tenant, sites, aujourdhui));
        Set<FournisseurId> fournisseurs = dessertes.stream().filter(desserte -> desserte.tenant().equals(tenant)
                && !desserte.fin().isBefore(aujourdhui) && sites.contains(desserte.site())).map(Desserte::fournisseur)
                .collect(Collectors.toSet());
        if (fournisseurs.size() > ReferentielBorne.MAXIMUM) {
            throw new FournisseursVisiblesTropNombreux();
        }
        return fournisseurs;
    }

    @Override
    public Map<SiteId, Set<FournisseurId>> fournisseursParSite(LocataireId tenant, Set<SiteId> sites, LocalDate aujourdhui) {
        appels.add(List.of("parSite", tenant, sites, aujourdhui));
        return dessertes.stream().filter(desserte -> desserte.tenant().equals(tenant) && !desserte.fin().isBefore(aujourdhui)
                && sites.contains(desserte.site())).collect(Collectors.groupingBy(Desserte::site,
                Collectors.mapping(Desserte::fournisseur, Collectors.toSet())));
    }

    List<List<Object>> appels() {
        return List.copyOf(appels);
    }

    private record Desserte(LocataireId tenant, FournisseurId fournisseur, LocalDate fin, SiteId site) {
    }
}
