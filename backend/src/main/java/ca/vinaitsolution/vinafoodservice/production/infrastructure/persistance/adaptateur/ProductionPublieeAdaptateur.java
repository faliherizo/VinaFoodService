package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PertesAgregeesVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionsServiesVue;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Agrégats publiés de la production (VF-24) : deux requêtes JPQL au texte fixe et paramétrées, groupées en base, sous la portée
 * RLS du tenant, limitées à {@value ProductionPubliee#FAITS_MAX} + 1 lignes.
 */
@Component
public class ProductionPublieeAdaptateur implements ProductionPubliee {

    private static final String SERVIES = "select p.siteId, p.typeRepasId, p.recetteId, max(p.nomMets), sum(p.servie)"
            + " from ProductionJpa p where p.locataireId = :locataire and p.siteId in :sites and p.jour between :du and :au"
            + " and p.servie is not null and str(p.siteId) || '|' || str(p.jour) || '|' || str(p.typeRepasId) not in :exclus"
            + " group by p.siteId, p.typeRepasId, p.recetteId order by p.siteId, p.typeRepasId, p.recetteId";
    private static final String PERTES = "select p.siteId, p.typeRepasId, p.objetNature, p.objetId, max(p.objetNom),"
            + " sum(case when p.objetNature = 'METS' then p.quantite else 0 end), sum(p.valeur),"
            + " max(case when p.valeurPartielle = true then 1 else 0 end), sum(case when p.valeur is null then 1 else 0 end),"
            + " p.categorieId, p.causeId"
            + " from PerteJpa p where p.locataireId = :locataire and p.siteId in :sites and p.jour between :du and :au"
            + " and not exists (select c.id from PerteJpa c where c.locataireId = p.locataireId and c.corrigeId = p.id)"
            + " group by p.siteId, p.typeRepasId, p.objetNature, p.objetId, p.categorieId, p.causeId"
            + " order by p.siteId, p.objetNature, p.objetId, p.categorieId, p.causeId";

    private static final String AUCUN_EXCLU = "-";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ProductionPublieeAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PortionsServiesVue> portionsServies(LocataireId locataire, Fenetre fenetre) {
        if (fenetre.sites().isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return parametrer(entites.createQuery(SERVIES, Object[].class), locataire, fenetre)
                .setParameter("exclus", exclus(fenetre)).getResultList().stream()
                .map(ligne -> new PortionsServiesVue((UUID) ligne[0], (UUID) ligne[1], (UUID) ligne[2], (String) ligne[3],
                        (BigDecimal) ligne[4])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PertesAgregeesVue> pertes(LocataireId locataire, Fenetre fenetre) {
        if (fenetre.sites().isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return parametrer(entites.createQuery(PERTES, Object[].class), locataire, fenetre).getResultList().stream()
                .map(ProductionPublieeAdaptateur::pertes).toList();
    }

    /** Clés des repas exclus ; une clé impossible quand il n'y en a aucun (une liste vide ne se lie pas à {@code not in}). */
    private static List<String> exclus(Fenetre fenetre) {
        return fenetre.exclus().isEmpty() ? List.of(AUCUN_EXCLU) : fenetre.exclus().stream().map(RepasExclu::cle).toList();
    }

    private static PertesAgregeesVue pertes(Object[] ligne) {
        return new PertesAgregeesVue(new PertesAgregeesVue.Lieu((UUID) ligne[0], Optional.ofNullable((UUID) ligne[1])),
                new PertesAgregeesVue.Objet((String) ligne[2], (UUID) ligne[3], (String) ligne[4]), (BigDecimal) ligne[5],
                new PertesAgregeesVue.Valeur(Optional.ofNullable((BigDecimal) ligne[6]), ((Number) ligne[7]).intValue() > 0,
                        ((Number) ligne[8]).intValue()), new PertesAgregeesVue.Classement((UUID) ligne[9], (UUID) ligne[10]));
    }

    private static <T> TypedQuery<T> parametrer(TypedQuery<T> requete, LocataireId locataire, Fenetre fenetre) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("sites", fenetre.sites())
                .setParameter("du", fenetre.du()).setParameter("au", fenetre.au()).setMaxResults(FAITS_MAX + 1);
    }
}
