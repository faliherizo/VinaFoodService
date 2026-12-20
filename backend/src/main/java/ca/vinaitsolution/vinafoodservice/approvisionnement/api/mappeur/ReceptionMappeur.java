package ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AvisLivraisonReceptionReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ActeReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ArticleReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ConstatReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.MotifRetourReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionDetailReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionResumeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReferencesReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.RemboursementReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.RetourReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SubstitutionReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionResumeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Vues des réceptions → réponses de l'API ; écart au bon et quantité gardée calculés par le domaine (EF-41). */
public final class ReceptionMappeur {

    private static final String A_RECEVOIR = ReceptionResumeVue.A_RECEVOIR;

    private ReceptionMappeur() {
    }

    public static PageReponse<ReceptionResumeReponse> receptions(Page<ReceptionResumeVue> page) {
        return new PageReponse<>(page.elements().stream().map(vue -> new ReceptionResumeReponse(ApprovisionnementMappeur.commande(
                vue.commande()), vue.etatReception())).toList(), page.page(), page.taille(), page.total(), page.totalPages());
    }

    public static ReferencesReceptionReponse references(List<MotifRetourVue> motifs) {
        return new ReferencesReceptionReponse(motifs.stream().map(motif -> new MotifRetourReponse(motif.id(), motif.code(), motif.libelles(),
                motif.estEnVigueur())).toList());
    }

    public static ReceptionDetailReponse detail(ReceptionDetailVue vue) {
        Optional<ReceptionVue> reception = vue.reception();
        Map<DenreeId, ConstatSaisi> constats = reception.map(ReceptionVue::constats).orElse(List.of()).stream()
                .collect(Collectors.toMap(ConstatSaisi::denree, Function.identity()));
        List<ArticleReceptionReponse> articles = vue.commande().lignes().stream().filter(ligne -> ligne.commandee().quantite().signum() > 0)
                .map(ligne -> article(ligne, constats)).toList();
        BigDecimal retours = articles.stream().filter(article -> article.constat() != null)
                .map(article -> article.constat().quantiteRetournee().multiply(prixEffectif(article, constats)))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_UP);
        return new ReceptionDetailReponse(ApprovisionnementMappeur.commande(vue.commande().commande()),
                reception.map(lue -> lue.suivi().etat().name()).orElse(A_RECEVOIR), reception.map(lue -> lue.suivi().version()).orElse(0L),
                reception.map(lue -> lue.bon().numero()).orElse(null), reception.map(lue -> lue.bon().livreLe()).orElse(null),
                reception.map(lue -> acte(lue.suivi().commencee())).orElse(null),
                reception.flatMap(lue -> lue.suivi().attestee()).map(ReceptionMappeur::acte).orElse(null), articles, retours,
                reception.flatMap(ReceptionVue::remboursement).map(ReceptionMappeur::remboursement).orElse(null),
                vue.avis().map(ReceptionMappeur::avis).orElse(null));
    }

    static AvisLivraisonReceptionReponse avis(AvisDetailVue vue) {
        return new AvisLivraisonReceptionReponse(vue.avis().id(), vue.avis().numero(), vue.avis().recuLe(), vue.livraisonPrevue().orElse(null),
                vue.conforme(), vue.ecarts().stream().map(ReceptionMappeur::ecart).toList());
    }

    private static AvisLivraisonReceptionReponse.EcartAvisReponse ecart(EcartVue vue) {
        return new AvisLivraisonReceptionReponse.EcartAvisReponse(vue.type(), vue.commandee().map(ligne ->
                new AvisLivraisonReceptionReponse.LigneCommandeeReponse(ligne.codeProduit(), ligne.denree(), ligne.format(), ligne.quantite()))
                .orElse(null), vue.annoncee().map(ligne -> new AvisLivraisonReceptionReponse.LigneAnnonceeReponse(ligne.codeProduit(),
                ligne.quantite(), ligne.lot().orElse(null), ligne.peremption().orElse(null))).orElse(null), vue.difference());
    }

    private static BigDecimal prixEffectif(ArticleReceptionReponse article, Map<DenreeId, ConstatSaisi> constats) {
        return constats.get(new DenreeId(article.denreeId())).constat().prixEffectif(article.prix());
    }

    private static ArticleReceptionReponse article(LigneCommandeVue ligne, Map<DenreeId, ConstatSaisi> constats) {
        LigneCommandeVue.Denree denree = ligne.denree();
        ArticleAttendu attendu = new ArticleAttendu(new DenreeId(denree.id()), denree.nom(), new UniteId(denree.uniteId()),
                ligne.article().facteur(), new ArticleAttendu.Commande(ligne.commandee().quantite(), ligne.commandee().prix()));
        ConstatReceptionReponse constat = Optional.ofNullable(constats.get(attendu.denree()))
                .map(saisi -> constat(attendu, saisi)).orElse(null);
        return new ArticleReceptionReponse(denree.id(), denree.nom(), denree.uniteId(), ligne.article().codeProduit(),
                ligne.article().format(), ligne.article().facteur(), ligne.commandee().quantite(), ligne.commandee().prix(), constat);
    }

    private static ConstatReceptionReponse constat(ArticleAttendu attendu, ConstatSaisi saisi) {
        ConstatArticle constat = saisi.constat();
        return new ConstatReceptionReponse(constat.livree().valeur(), constat.retournee(), constat.acceptee(),
                constat.retour().map(retour -> retour.motif().valeur()).orElse(null),
                constat.substitution().map(produit -> new SubstitutionReceptionReponse(produit.description(), produit.prix().orElse(null),
                        produit.estAcceptee())).orElse(null),
                constat.peremption().orElse(null), constat.lot().map(NumeroLotFournisseur::valeur).orElse(null),
                attendu.ecart(constat).name(), acte(saisi.saisie()));
    }

    private static RemboursementReceptionReponse remboursement(ReceptionVue.RemboursementVue demande) {
        return new RemboursementReceptionReponse(demande.numero(), demande.montant(), demande.emiseLe(),
                demande.retours().stream().map(ReceptionMappeur::retour).toList());
    }

    private static RetourReceptionReponse retour(RetourFournisseur retour) {
        UUID motif = retour.retour().motif().valeur();
        return new RetourReceptionReponse(retour.denree().valeur(), retour.nom(), motif, retour.retour().quantite().valeur(), retour.prix(),
                retour.montant());
    }

    private static ActeReceptionReponse acte(Acte acte) {
        return new ActeReceptionReponse(acte.par().sujet(), acte.le());
    }
}
