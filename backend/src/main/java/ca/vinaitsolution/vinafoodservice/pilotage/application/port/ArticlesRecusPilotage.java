package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ArticleRecuPilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Articles des réceptions attestées de plusieurs sites, livrés sur des jours, lus en une fois et rendus par site (couche
 * anticorruption vers l'approvisionnement, VF-39) ; au-delà de la borne de l'approvisionnement, la lecture échoue.
 */
public interface ArticlesRecusPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 60 000 articles reçus")
    Map<UUID, List<ArticleRecuPilotageVue>> articles(LocataireId locataire, CriteresJoursSites criteres);
}
