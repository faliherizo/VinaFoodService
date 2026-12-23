package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.FournisseursVisiblesTropNombreux;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.ContratRepositoryAdaptateur.Depots;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ContratJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixConvenuJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.SiteContratJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.mappeur.TarificationVueMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Projections des contrats : filtre et pagination en base (JPQL au texte fixe, filtre absent neutralisé par son indicateur) ; les
 * sites et le nombre de prix convenus de la page sont lus en une requête chacun. L'état découle de la période et du jour donné.
 */
@Component
public class ContratLectureAdaptateur implements ContratLecture {

    private static final UUID AUCUN = new UUID(0, 0);
    private static final String FILTRES = " from ContratJpa c where c.locataireId = :locataire"
            + " and (:tousFournisseurs = true or c.fournisseurId = :fournisseur)"
            + " and (:tousSites = true or exists (select 1 from SiteContratJpa s where s.locataireId = c.locataireId"
            + "      and s.contratId = c.id and s.siteId in :sites))";
    private static final String DESSERVANT = "select distinct c.fournisseurId from ContratJpa c where c.locataireId = :locataire"
            + " and c.fin >= :jour and exists (select 1 from SiteContratJpa s where s.locataireId = c.locataireId"
            + " and s.contratId = c.id and s.siteId in :sites)";
    private static final String PAR_SITE = "select distinct s.siteId, c.fournisseurId from ContratJpa c join SiteContratJpa s"
            + " on s.locataireId = c.locataireId and s.contratId = c.id"
            + " where c.locataireId = :locataire and c.fin >= :jour and s.siteId in :sites";
    private static final String PAGE = "select c" + FILTRES + " order by c.debut desc, c.numero";
    private static final String TOTAL = "select count(c)" + FILTRES;
    private static final String NOMBRES = "select p.contratId, count(p) from PrixConvenuJpa p where p.locataireId = :locataire"
            + " and p.contratId in :contrats group by p.contratId";

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ContratLectureAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ContratVue> contrats(LocataireId locataire, CriteresContrats criteres, Pagination pagination) {
        portee.appliquer(locataire);
        List<ContratJpa> page = parametrer(entites.createQuery(PAGE, ContratJpa.class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = parametrer(entites.createQuery(TOTAL, Long.class), locataire, criteres).getSingleResult();
        List<UUID> ids = page.stream().map(ContratJpa::id).toList();
        Map<UUID, List<UUID>> sites = sites(locataire, ids);
        Map<UUID, Long> nombres = ids.isEmpty() ? Map.of() : entites.createQuery(NOMBRES, Object[].class)
                .setParameter("locataire", locataire.valeur()).setParameter("contrats", ids).getResultStream()
                .collect(Collectors.toMap(ligne -> (UUID) ligne[0], ligne -> ((Number) ligne[1]).longValue()));
        return new Page<>(page.stream().map(contrat -> TarificationVueMappeur.contrat(contrat,
                sites.getOrDefault(contrat.id(), List.of()), nombres.getOrDefault(contrat.id(), 0L).intValue(),
                criteres.aujourdhui())).toList(), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContratDetailVue> contrat(LocataireId locataire, ContratId contrat, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return depots.contrats().findByLocataireIdAndId(locataire.valeur(), contrat.valeur()).map(trouve -> {
            List<PrixConvenuJpa> prix = depots.prixConvenus().findByLocataireIdAndContratIdOrderByRang(locataire.valeur(),
                    trouve.id());
            ContratVue vue = TarificationVueMappeur.contrat(trouve, sites(locataire, List.of(trouve.id()))
                    .getOrDefault(trouve.id(), List.of()), prix.size(), aujourdhui);
            return new ContratDetailVue(vue, prix.stream().map(TarificationVueMappeur::prixConvenu).toList());
        });
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public Set<FournisseurId> fournisseursDesservant(LocataireId locataire, Set<SiteId> sites, LocalDate aujourdhui) {
        if (sites.isEmpty()) {
            return Set.of();
        }
        portee.appliquer(locataire);
        List<UUID> lus = entites.createQuery(DESSERVANT, UUID.class).setParameter("locataire", locataire.valeur())
                .setParameter("jour", aujourdhui).setParameter("sites", sites.stream().map(SiteId::valeur).collect(Collectors.toSet()))
                .setMaxResults(ReferentielBorne.MAXIMUM + 1).getResultList();
        if (lus.size() > ReferentielBorne.MAXIMUM) {
            throw new FournisseursVisiblesTropNombreux();
        }
        return lus.stream().map(FournisseurId::new).collect(Collectors.toSet());
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public Map<SiteId, Set<FournisseurId>> fournisseursParSite(LocataireId locataire, Set<SiteId> sites, LocalDate aujourdhui) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return entites.createQuery(PAR_SITE, Object[].class).setParameter("locataire", locataire.valeur()).setParameter("jour", aujourdhui)
                .setParameter("sites", sites.stream().map(SiteId::valeur).collect(Collectors.toSet())).getResultList().stream()
                .collect(Collectors.groupingBy(ligne -> new SiteId((UUID) ligne[0]),
                        Collectors.mapping(ligne -> new FournisseurId((UUID) ligne[1]), Collectors.toSet())));
    }

    private Map<UUID, List<UUID>> sites(LocataireId locataire, List<UUID> contrats) {
        if (contrats.isEmpty()) {
            return Map.of();
        }
        return depots.sites().findByLocataireIdAndContratIdInOrderBySiteId(locataire.valeur(), contrats).stream()
                .collect(Collectors.groupingBy(SiteContratJpa::contratId,
                        Collectors.mapping(SiteContratJpa::siteId, Collectors.toList())));
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, CriteresContrats criteres) {
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("tousFournisseurs", criteres.fournisseur().isEmpty())
                .setParameter("fournisseur", criteres.fournisseur().map(FournisseurId::valeur).orElse(AUCUN))
                .setParameter("tousSites", criteres.sites().isEmpty())
                .setParameter("sites", criteres.sites().filter(sites -> !sites.isEmpty())
                        .map(sites -> sites.stream().map(SiteId::valeur).collect(Collectors.toSet())).orElse(Set.of(AUCUN)));
    }
}
