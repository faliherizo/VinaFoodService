package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsOrigineLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.QuantiteOrigineVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Somme des mouvements d'une origine au site, par denrée, lue du journal en HQL sous la RLS du tenant (ADR 0123, 0131, 0189). */
@Repository
public class MouvementsOrigineLectureAdaptateur implements MouvementsOrigineLecture {

    static final String QUANTITES = """
            select m.denreeId, m.uniteId, sum(m.quantite) from MouvementJpa m
            where m.locataireId = :locataire and m.siteId = :site and m.origineType = :type and m.origineId = :origine
            group by m.denreeId, m.uniteId""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public MouvementsOrigineLectureAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "un mouvement par denrée et par origine (clé d'idempotence du journal)")
    public Map<DenreeId, QuantiteOrigineVue> quantites(LocataireId locataire, SiteId site, OrigineMouvement origine) {
        portee.appliquer(locataire);
        return entites.createQuery(QUANTITES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("type", origine.type().name()).setParameter("origine", origine.id())
                .getResultList().stream()
                .map(ligne -> Map.entry(new DenreeId((UUID) ligne[0]), new QuantiteOrigineVue((BigDecimal) ligne[2],
                        new UniteId((UUID) ligne[1]))))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (premiere, seconde) -> premiere));
    }
}
