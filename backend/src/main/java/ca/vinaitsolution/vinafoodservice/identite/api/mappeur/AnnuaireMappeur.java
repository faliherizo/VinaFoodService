package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.CorrespondanceGroupeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.EntreeJournalAccesReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ParametresAnnuaireReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.PlageReseauReponse;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PlageReseauVue;

import java.util.function.Function;

/** Vues de l'annuaire, des plages internes et du journal des accès → réponses HTTP. */
public final class AnnuaireMappeur {

    private AnnuaireMappeur() {
    }

    public static ParametresAnnuaireReponse parametres(ParametresAnnuaireVue vue) {
        ParametresAnnuaireVue.Champs champs = vue.champs().orElse(new ParametresAnnuaireVue.Champs(null, null, null, null, null, null));
        return new ParametresAnnuaireReponse(vue.estActif(), champs.url(), champs.baseRecherche(), champs.attributIdentifiant(),
                champs.baseGroupes(), champs.compteService(), champs.certificatAutorite(), vue.secretServiceConfigure(), vue.version());
    }

    public static PageReponse<CorrespondanceGroupeReponse> correspondances(Page<CorrespondanceGroupeVue> page) {
        return pagine(page, vue -> new CorrespondanceGroupeReponse(vue.id(), vue.groupe(), vue.roleId()));
    }

    public static PageReponse<PlageReseauReponse> plages(Page<PlageReseauVue> page) {
        return pagine(page, vue -> new PlageReseauReponse(vue.id(), vue.plage(), vue.libelle()));
    }

    public static PageReponse<EntreeJournalAccesReponse> journal(Page<EntreeJournalAccesVue> page) {
        return pagine(page, vue -> new EntreeJournalAccesReponse(vue.horodatage(), vue.nature(), vue.sujet(), vue.methode(), vue.origine(),
                vue.detail()));
    }

    private static <V, R> PageReponse<R> pagine(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }
}
