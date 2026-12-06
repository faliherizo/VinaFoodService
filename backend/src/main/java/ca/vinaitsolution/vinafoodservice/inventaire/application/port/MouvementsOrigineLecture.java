package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.QuantiteOrigineVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Map;

/** Quantités signées déjà écrites au journal par une origine à un site, par denrée (correction d'une perte, ADR 0131). */
public interface MouvementsOrigineLecture {

    @LectureComposeeBornee(borne = "un mouvement par denrée et par origine (clé d'idempotence du journal)")
    Map<DenreeId, QuantiteOrigineVue> quantites(LocataireId locataire, SiteId site, OrigineMouvement origine);
}
