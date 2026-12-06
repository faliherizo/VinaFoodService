package ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur;

import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.CongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.DureeCongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.EmplacementCongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LieuCongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LieuLotReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LotReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ProduitCongeleReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ReferencesCongelationReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.SurplusCongelableReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferencesCongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Echeance;

/** Vues des lots et du registre de congélation → réponses de l'API ; une valeur absente devient {@code null}. */
public final class LotsMappeur {

    private LotsMappeur() {
    }

    public static LotReponse lot(LotVue vue) {
        LotLuVue lot = vue.lot();
        return new LotReponse(lot.id(), lot.denreeId(), vue.code(), vue.nom(), lot.uniteId(), lot.numero().orElse(null), lot.restant(),
                lot.peremption().orElse(null), lot.congeleLe().orElse(null),
                lot.lieuId().map(lieu -> new LieuLotReponse(lieu, vue.nomLieu().orElse(null))).orElse(null),
                vue.echeance().map(Echeance::name).orElse(null));
    }

    public static CongelationReponse congelation(CongelationVue vue) {
        CongelationLueVue congelation = vue.congelation();
        CongelationLueVue.Produit produit = congelation.produit();
        CongelationLueVue.Conservation conservation = congelation.conservation();
        CongelationLueVue.Emplacement emplacement = congelation.emplacement();
        return new CongelationReponse(congelation.id(), new ProduitCongeleReponse(produit.type().name(), produit.nom(),
                produit.denreeId().orElse(null), produit.lotId().orElse(null), produit.numeroLot().orElse(null),
                produit.surplusId().orElse(null)), congelation.quantites().congelee(), congelation.quantites().restante(),
                congelation.quantites().uniteId().orElse(null), conservation.congeleLe(),
                new DureeCongelationReponse(conservation.dureeId(), conservation.dureeCode()),
                new EmplacementCongelationReponse(emplacement.lieuId(), emplacement.nomLieu(), emplacement.precision().orElse(null)),
                conservation.utiliserAuPlusTard(), vue.echeance().map(Echeance::name).orElse(null), vue.nomAuteur().orElse(null),
                congelation.trace().enregistreLe());
    }

    public static ReferencesCongelationReponse references(ReferencesCongelationVue vue) {
        return new ReferencesCongelationReponse(vue.lieux().stream().map(lieu -> new LieuCongelationReponse(lieu.id(), lieu.code(),
                lieu.nom())).toList(), InventaireMappeur.references(vue.durees()), vue.surplus().stream()
                .map(congelable -> new SurplusCongelableReponse(congelable.surplus().id(), congelable.surplus().nomMets(),
                        congelable.surplus().portions(), congelable.portionsCongelables(), congelable.surplus().jour(),
                        congelable.surplus().utiliserAuPlusTard())).toList());
    }
}
