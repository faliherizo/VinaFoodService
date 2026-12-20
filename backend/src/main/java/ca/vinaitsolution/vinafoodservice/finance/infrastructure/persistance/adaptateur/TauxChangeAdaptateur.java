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
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.TauxChangeSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Référentiel des taux de change du tenant (VF-44 ; ADR 0172) : ajout seul, lectures sous la portée du tenant (RLS). */
@Repository
public class TauxChangeAdaptateur implements TauxChangeRepository, TauxChangeLecture {

    private static final String AUCUNE = "";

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
        entites.createNativeQuery(TauxChangeSql.INSERTION).setParameter("locataire", taux.locataire().valeur())
                .setParameter("id", taux.id().valeur()).setParameter("devise", taux.devise().code())
                .setParameter("date", taux.dateEffet()).setParameter("taux", taux.taux())
                .setParameter("source", taux.origine().source().name()).setParameter("par", taux.origine().ajout().par().sujet())
                .setParameter("le", taux.origine().ajout().le()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TauxChange> candidats(LocataireId locataire, Devise devise, LocalDate jour) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(TauxChangeSql.CANDIDATS).setParameter("locataire", locataire.valeur())
                .setParameter("devise", devise.code()).setParameter("jour", jour).getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> taux(locataire, colonnes)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TauxChangeVue> taux(LocataireId locataire, Optional<Devise> devise, Pagination pagination) {
        portee.appliquer(locataire);
        long total = ((Number) entites.createNativeQuery(TauxChangeSql.NOMBRE).setParameter("locataire", locataire.valeur())
                .setParameter("toutesDevises", devise.isEmpty()).setParameter("devise", devise.map(Devise::code).orElse(AUCUNE))
                .getSingleResult()).longValue();
        List<?> lignes = entites.createNativeQuery(TauxChangeSql.PAGE).setParameter("locataire", locataire.valeur())
                .setParameter("toutesDevises", devise.isEmpty()).setParameter("devise", devise.map(Devise::code).orElse(AUCUNE))
                .setParameter("taille", pagination.taille()).setParameter("decalage", pagination.decalage()).getResultList();
        return new Page<>(lignes.stream().map(Object[].class::cast).map(TauxChangeAdaptateur::vue).toList(), pagination.page(),
                pagination.taille(), total);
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
