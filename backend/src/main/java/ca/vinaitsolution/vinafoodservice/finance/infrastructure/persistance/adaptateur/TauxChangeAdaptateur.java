package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Référentiel des taux de change du tenant (VF-44 ; ADR 0172, 0189) : ajout seul en HQL, lectures sous la portée du tenant (RLS). */
@Repository
public class TauxChangeAdaptateur implements TauxChangeRepository, TauxChangeLecture {

    private static final String AUCUNE = "";
    private static final String INSERTION = """
            insert into TauxChangeJpa (locataireId, id, devise, dateEffet, taux, source, saisiPar, saisiLe)
            values (:locataire, :id, :devise, :date, :taux, :source, :par, :le)""";
    private static final String COLONNES = "select t.id, t.devise, t.dateEffet, t.taux, t.source, t.saisiPar, t.saisiLe ";
    /** Taux de la date d'effet la plus récente qui ne dépasse pas le jour, pour une devise. */
    private static final String CANDIDATS = COLONNES + """
            from TauxChangeJpa t where t.locataireId = :locataire and t.devise = :devise and t.dateEffet = (
                select max(m.dateEffet) from TauxChangeJpa m where m.locataireId = :locataire and m.devise = :devise
                and m.dateEffet <= :jour)""";
    private static final String FILTRE = " from TauxChangeJpa t where t.locataireId = :locataire and (:toutesDevises = true or t.devise = :devise)";
    private static final String NOMBRE = "select count(*)" + FILTRE;
    private static final String PAGE = COLONNES + FILTRE + " order by t.dateEffet desc, t.saisiLe desc, t.id";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public TauxChangeAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(TauxChange taux) {
        portee.appliquer(taux.locataire());
        entites.createQuery(INSERTION).setParameter("locataire", taux.locataire().valeur())
                .setParameter("id", taux.id().valeur()).setParameter("devise", taux.devise().code())
                .setParameter("date", taux.dateEffet()).setParameter("taux", taux.taux())
                .setParameter("source", taux.origine().source().name()).setParameter("par", taux.origine().ajout().par().sujet())
                .setParameter("le", taux.origine().ajout().le()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TauxChange> candidats(LocataireId locataire, Devise devise, LocalDate jour) {
        portee.appliquer(locataire);
        return entites.createQuery(CANDIDATS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("devise", devise.code()).setParameter("jour", jour).getResultList().stream()
                .map(colonnes -> taux(locataire, colonnes)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TauxChangeVue> taux(LocataireId locataire, Optional<Devise> devise, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery(NOMBRE, Long.class), locataire, devise).getSingleResult();
        List<Object[]> lignes = filtrer(entites.createQuery(PAGE, Object[].class), locataire, devise)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(lignes.stream().map(TauxChangeAdaptateur::vue).toList(), pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, Optional<Devise> devise) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("toutesDevises", devise.isEmpty())
                .setParameter("devise", devise.map(Devise::code).orElse(AUCUNE));
    }

    private static TauxChange taux(LocataireId locataire, Object[] colonnes) {
        return new TauxChange(new TauxChangeId((UUID) colonnes[0]), locataire, new Devise(((String) colonnes[1]).strip()),
                (LocalDate) colonnes[2], (BigDecimal) colonnes[3], new TauxChange.Origine(SourceTaux.valueOf((String) colonnes[4]),
                new Acte(new Acteur((String) colonnes[5]), (Instant) colonnes[6])));
    }

    private static TauxChangeVue vue(Object[] colonnes) {
        return new TauxChangeVue((UUID) colonnes[0], ((String) colonnes[1]).strip(), (LocalDate) colonnes[2],
                sansZerosInutiles((BigDecimal) colonnes[3]), (String) colonnes[4], (String) colonnes[5], (Instant) colonnes[6]);
    }

    /** Taux sans les zéros de remplissage de la colonne (1.3500000000 → 1.35), jamais en notation exponentielle (10, pas 1E+1). */
    static BigDecimal sansZerosInutiles(BigDecimal taux) {
        BigDecimal reduit = taux.stripTrailingZeros();
        return reduit.scale() < 0 ? reduit.setScale(0) : reduit;
    }
}
