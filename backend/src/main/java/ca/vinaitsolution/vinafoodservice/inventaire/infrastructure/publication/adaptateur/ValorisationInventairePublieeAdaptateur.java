package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Implémente le port publié : deux requêtes HQL au texte fixe et paramétrées (ADR 0189) sur le journal des mouvements, agrégées par site. La
 * consommation retient les natures {@code SORTIE_PRODUCTION} et {@code PERTE} (ADR 0179) : une sortie pour le service traiteur,
 * un transfert ou un ajustement de compte n'est pas une denrée consommée par les convives du site. La RLS isole le tenant, la
 * requête le filtre aussi.
 */
@Component
public class ValorisationInventairePublieeAdaptateur implements ValorisationInventairePubliee {

    static final String VALEURS = """
            select m.siteId, sum(m.valeur) from MouvementJpa m
            where m.locataireId = :locataire and m.siteId in (:sites) and m.survenuLe < :jusqua group by m.siteId order by m.siteId""";
    static final String CONSOMMATIONS = """
            select m.siteId, sum(m.valeur) from MouvementJpa m
            where m.locataireId = :locataire and m.siteId in (:sites) and m.nature in (:natures)
              and m.survenuLe >= :depuis and m.survenuLe < :jusqua group by m.siteId order by m.siteId""";
    private static final List<String> CONSOMMEES = List.of(NatureMouvement.SORTIE_PRODUCTION.name(), NatureMouvement.PERTE.name());

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ValorisationInventairePublieeAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua) {
        if (borner(sites)) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return lire(entites.createQuery(VALEURS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(sites)).setParameter("jusqua", jusqua), BigDecimal::plus);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> consommations(LocataireId locataire, Fenetre fenetre) {
        if (borner(fenetre.sites()) || !fenetre.depuis().isBefore(fenetre.jusqua())) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return lire(entites.createQuery(CONSOMMATIONS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(fenetre.sites())).setParameter("natures", CONSOMMEES)
                .setParameter("depuis", fenetre.depuis()).setParameter("jusqua", fenetre.jusqua()), BigDecimal::negate);
    }

    /** Vrai si rien n'est à lire ; au-delà de la borne, refus (jamais une lecture tronquée). */
    private static boolean borner(Set<UUID> sites) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture de la valorisation");
        }
        return sites.isEmpty();
    }

    /** Une ligne par site, dans l'ordre de la base ; le signe du montant est celui que le port publie. */
    private static Map<UUID, BigDecimal> lire(TypedQuery<Object[]> requete, UnaryOperator<BigDecimal> signe) {
        Map<UUID, BigDecimal> parSite = new LinkedHashMap<>();
        requete.getResultList().forEach(ligne -> parSite.put((UUID) ligne[0], signe.apply((BigDecimal) ligne[1])));
        return parSite;
    }
}
