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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Somme des mouvements d'une origine au site, par denrée, lue du journal sous la RLS du tenant (ADR 0123, 0131). */
@Repository
public class MouvementsOrigineLectureAdaptateur implements MouvementsOrigineLecture {

    static final String QUANTITES = "SELECT denree_id, unite_id, sum(quantite) AS quantite FROM inventaire.mouvement "
            + "WHERE locataire_id = :locataire AND site_id = :site AND origine_type = :type AND origine_id = :origine "
            + "GROUP BY denree_id, unite_id";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public MouvementsOrigineLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "un mouvement par denrée et par origine (clé d'idempotence du journal)")
    public Map<DenreeId, QuantiteOrigineVue> quantites(LocataireId locataire, SiteId site, OrigineMouvement origine) {
        portee.appliquer(locataire);
        return jdbc.sql(QUANTITES).param("locataire", locataire.valeur()).param("site", site.valeur()).param("type", origine.type().name())
                .param("origine", origine.id())
                .query((ligne, rang) -> Map.entry(new DenreeId(ligne.getObject("denree_id", UUID.class)), new QuantiteOrigineVue(
                        ligne.getBigDecimal("quantite"), new UniteId(ligne.getObject("unite_id", UUID.class))))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (premiere, seconde) -> premiere));
    }
}
