package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;

import java.util.Optional;

/** Projections des lots de reprise du tenant. */
public interface LotRepriseLecture {

    /** Lots du plus récent au plus ancien (numéro décroissant). */
    Page<LotRepriseVue> lots(LocataireId locataire, Pagination pagination);

    /** Vide si le lot est inconnu ou d'un autre tenant. */
    Optional<LotRepriseVue> lot(LocataireId locataire, LotRepriseId lot);

    /** Lignes du lot dans l'ordre du fichier, filtrées par statut ; page vide pour un lot inconnu. */
    Page<LigneLotVue> lignes(LocataireId locataire, LotRepriseId lot, Optional<StatutLigneReprise> statut, Pagination pagination);

    /** Rapport entier (au plus 5 000 lignes, borne du fichier) ; vide si le lot est inconnu. */
    Optional<RapportLotVue> rapport(LocataireId locataire, LotRepriseId lot);
}
