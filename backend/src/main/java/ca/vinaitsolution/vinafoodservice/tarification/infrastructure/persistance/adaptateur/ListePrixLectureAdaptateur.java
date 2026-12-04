package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ErreurLignePrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ErreurLignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.LignePrixJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ListePrixJpa;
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
 * Projections des listes de prix : filtres et pagination en base, par des requêtes JPQL au texte fixe et entièrement paramétrées (un
 * filtre absent est neutralisé par son indicateur, jamais par concaténation). La fin de vigueur d'une liste est la veille de la
 * liste non rejetée suivante du même fournisseur, calculée par sous-requête.
 */
@Component
public class ListePrixLectureAdaptateur implements ListePrixLecture {

    private static final UUID AUCUN = new UUID(0, 0);
    private static final String SUIVANTE = "(select min(s.enVigueurLe) from ListePrixJpa s where s.locataireId = l.locataireId"
            + " and s.fournisseurId = l.fournisseurId and s.etat <> 'REJETEE' and s.enVigueurLe > l.enVigueurLe)";
    private static final String FILTRES = " from ListePrixJpa l where l.locataireId = :locataire"
            + " and (:tousFournisseurs = true or l.fournisseurId = :fournisseur)"
            + " and (:tousVisibles = true or l.fournisseurId in :visibles)"
            + " and (:quarantaine = false or l.etat <> 'APPLIQUEE')";
    /** Les listes en examen d'abord : ce sont les seules qui attendent une décision ; les rejetées ne la masquent pas. */
    private static final String PAGE = "select l, " + SUIVANTE + FILTRES
            + " order by case when l.etat = 'EN_EXAMEN' then 0 else 1 end, l.enVigueurLe desc, l.chargeLe desc, l.id";
    private static final String TOTAL = "select count(l)" + FILTRES;
    private static final String UNE = "select l, " + SUIVANTE + " from ListePrixJpa l where l.locataireId = :locataire and l.id = :id";
    private static final String LIGNES_FILTRES = " from LignePrixJpa g where g.locataireId = :locataire and g.listeId = :liste"
            + " and (:tousStatuts = true or g.statut = :statut)";
    private static final String LIGNES = "select g" + LIGNES_FILTRES + " order by g.numero";
    private static final String LIGNES_TOTAL = "select count(g)" + LIGNES_FILTRES;

    private final ErreurLignePrixDepot erreurs;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ListePrixLectureAdaptateur(ErreurLignePrixDepot erreurs, EntityManager entites, PorteeLocataire portee) {
        this.erreurs = erreurs;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ListePrixVue> listes(LocataireId locataire, CriteresListesPrix criteres, Pagination pagination) {
        if (criteres.estVide()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        portee.appliquer(locataire);
        List<Object[]> page = parametrer(entites.createQuery(PAGE, Object[].class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = parametrer(entites.createQuery(TOTAL, Long.class), locataire, criteres).getSingleResult();
        return new Page<>(page.stream().map(ListePrixLectureAdaptateur::vue).toList(), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ListePrixVue> liste(LocataireId locataire, ListePrixId liste) {
        portee.appliquer(locataire);
        return entites.createQuery(UNE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("id", liste.valeur()).getResultStream().findFirst().map(ListePrixLectureAdaptateur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LignePrixVue> lignes(LocataireId locataire, ListePrixId liste, Optional<StatutLigne> statut, Pagination pagination) {
        portee.appliquer(locataire);
        List<LignePrixJpa> page = parametrer(entites.createQuery(LIGNES, LignePrixJpa.class), locataire, liste, statut)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = parametrer(entites.createQuery(LIGNES_TOTAL, Long.class), locataire, liste, statut).getSingleResult();
        Map<Integer, List<ErreurLignePrixJpa>> erreursParLigne = erreurs.findByLocataireIdAndListeIdAndNumeroInOrderByNumeroAscRangAsc(
                locataire.valeur(), liste.valeur(), page.stream().map(LignePrixJpa::numero).toList()).stream()
                .collect(Collectors.groupingBy(ErreurLignePrixJpa::numero));
        return new Page<>(page.stream().map(ligne -> TarificationVueMappeur.ligne(ligne,
                erreursParLigne.getOrDefault(ligne.numero(), List.of()))).toList(), pagination.page(), pagination.taille(), total);
    }

    private static ListePrixVue vue(Object[] ligne) {
        return TarificationVueMappeur.liste((ListePrixJpa) ligne[0], Optional.ofNullable((LocalDate) ligne[1]));
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, CriteresListesPrix criteres) {
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("tousFournisseurs", criteres.fournisseur().isEmpty())
                .setParameter("fournisseur", criteres.fournisseur().map(FournisseurId::valeur).orElse(AUCUN))
                .setParameter("tousVisibles", criteres.visibles().isEmpty())
                .setParameter("visibles", identifiants(criteres.visibles()))
                .setParameter("quarantaine", criteres.quarantaine());
    }

    /** Fournisseurs visibles ; une valeur sans effet quand tous le sont ({@code in} n'admet pas d'ensemble vide). */
    static Set<UUID> identifiants(Optional<Set<FournisseurId>> visibles) {
        return visibles.map(fournisseurs -> fournisseurs.stream().map(FournisseurId::valeur).collect(Collectors.toSet()))
                .orElse(Set.of(AUCUN));
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, ListePrixId liste,
                                                Optional<StatutLigne> statut) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("liste", liste.valeur())
                .setParameter("tousStatuts", statut.isEmpty()).setParameter("statut", statut.map(Enum::name).orElse(""));
    }
}
