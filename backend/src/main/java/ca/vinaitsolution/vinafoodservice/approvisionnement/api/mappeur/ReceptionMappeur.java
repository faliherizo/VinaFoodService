package ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AvisLivraisonReceptionReponse;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.EcartSubstitutionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LieuxReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.LivraisonPrecedenteReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.PhotoConstatReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ProduitSubstitueReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SoldeReliquatReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SubstitutsReceptionReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PhotoConstatVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SubstitutVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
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

    /**
     * Réception courante de la commande : ses articles sont les lignes commandées (première réception) ou le reliquat qu'elle attend
     * (réception suivante, VF-91), chacun avec sa quantité commandée à l'origine, ce qui reste à livrer et ses photos.
     */
    public static ReceptionDetailReponse detail(ReceptionDetailVue vue) {
        Optional<ReceptionVue> reception = vue.reception();
        Map<DenreeId, ConstatSaisi> constats = reception.map(ReceptionVue::constats).orElse(List.of()).stream()
                .collect(Collectors.toMap(ConstatSaisi::denree, Function.identity()));
        ReceptionVue.Livraison livraison = reception.map(ReceptionVue::livraison).orElse(ReceptionVue.Livraison.PREMIERE);
        Map<UUID, List<PhotoConstatReponse>> photos = reception.map(ReceptionVue::photos).orElse(List.of()).stream()
                .collect(Collectors.groupingBy(PhotoConstatVue::denree, Collectors.mapping(photo -> new PhotoConstatReponse(photo.id(),
                        photo.typeMedia(), photo.taille(), photo.deposeeLe()), Collectors.toList())));
        List<ArticleReceptionReponse> articles = vue.commande().lignes().stream()
                .map(ligne -> attendu(ligne, livraison.attendues())).flatMap(Optional::stream)
                .map(attendu -> article(attendu, constats, photos)).toList();
        BigDecimal retours = articles.stream().filter(article -> article.constat() != null)
                .map(article -> article.constat().quantiteRetournee().multiply(prixEffectif(article, constats)))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_UP);
        return new ReceptionDetailReponse(ApprovisionnementMappeur.commande(vue.commande().commande()),
                reception.map(lue -> lue.suivi().etat().name()).orElse(A_RECEVOIR), livraison.rang(), livraison.reliquat().name(),
                livraison.solde().map(solde -> new SoldeReliquatReponse(solde.motif().valeur(), solde.par().par().sujet(), solde.par().le()))
                        .orElse(null),
                livraison.precedentes().stream().map(precedente -> new LivraisonPrecedenteReponse(precedente.rang(),
                        precedente.bon().numero(), precedente.bon().livreLe(), precedente.attestee().map(ReceptionMappeur::acte).orElse(null)))
                        .toList(),
                reception.map(lue -> lue.suivi().version()).orElse(0L),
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

    /** Ligne commandée et article attendu : la ligne entière pour une première réception, son reliquat pour une suivante. */
    private record Attendu(LigneCommandeVue ligne, ArticleAttendu article) {
    }

    private static Optional<Attendu> attendu(LigneCommandeVue ligne, Optional<Map<DenreeId, BigDecimal>> attendues) {
        LigneCommandeVue.Denree denree = ligne.denree();
        DenreeId id = new DenreeId(denree.id());
        BigDecimal quantite = attendues.map(reliquat -> reliquat.getOrDefault(id, BigDecimal.ZERO)).orElse(ligne.commandee().quantite());
        if (quantite.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Attendu(ligne, new ArticleAttendu(id, denree.nom(), new UniteId(denree.uniteId()), ligne.article().facteur(),
                new ArticleAttendu.Commande(quantite, ligne.commandee().prix()))));
    }

    private static ArticleReceptionReponse article(Attendu attendu, Map<DenreeId, ConstatSaisi> constats,
                                                   Map<UUID, List<PhotoConstatReponse>> photos) {
        LigneCommandeVue ligne = attendu.ligne();
        LigneCommandeVue.Denree denree = ligne.denree();
        Optional<ConstatSaisi> saisi = Optional.ofNullable(constats.get(attendu.article().denree()));
        return new ArticleReceptionReponse(denree.id(), denree.nom(), denree.uniteId(), ligne.article().codeProduit(),
                ligne.article().format(), ligne.article().facteur(), attendu.article().commande().quantite(), ligne.commandee().quantite(),
                ligne.commandee().prix(), saisi.map(constat -> attendu.article().restante(constat.constat())).orElse(null),
                saisi.map(constat -> constat(attendu.article(), constat)).orElse(null), photos.getOrDefault(denree.id(), List.of()));
    }

    private static ConstatReceptionReponse constat(ArticleAttendu attendu, ConstatSaisi saisi) {
        ConstatArticle constat = saisi.constat();
        return new ConstatReceptionReponse(constat.livree().valeur(), constat.retournee(), constat.acceptee(),
                constat.retour().map(retour -> retour.motif().valeur()).orElse(null),
                constat.substitution().map(produit -> substitution(attendu, constat, produit)).orElse(null),
                constat.peremption().orElse(null), constat.lot().map(NumeroLotFournisseur::valeur).orElse(null),
                constat.lieu().map(LieuStockageId::valeur).orElse(null), attendu.ecart(constat).name(), acte(saisi.saisie()));
    }

    private static SubstitutionReceptionReponse substitution(ArticleAttendu attendu, ConstatArticle constat, Substitution substitution) {
        return new SubstitutionReceptionReponse(substitution.description(), substitution.prix().orElse(null), substitution.estAcceptee(),
                substitution.produit().map(ReceptionMappeur::produit).orElse(null),
                attendu.ecartSubstitution(constat).map(ecart -> new EcartSubstitutionReponse(ecart.prixCommande(), ecart.prixSubstitut(),
                        ecart.ecartPrix(), ecart.facteurCommande(), ecart.facteurSubstitut(), ecart.prixUnitaireCommande(),
                        ecart.prixUnitaireSubstitut())).orElse(null));
    }

    private static ProduitSubstitueReponse produit(ProduitSubstitue produit) {
        return new ProduitSubstitueReponse(produit.denree().valeur(), produit.nom(), produit.article().valeur(),
                produit.conditionnement().codeProduit(), produit.conditionnement().format(), produit.facteur(), produit.unite().valeur(),
                produit.prixConvenu());
    }

    public static LieuxReceptionReponse lieux(List<LieuReceptionVue> lieux) {
        return new LieuxReceptionReponse(lieux.stream().map(lieu -> new LieuxReceptionReponse.Lieu(lieu.id(), lieu.code(), lieu.nom()))
                .toList());
    }

    public static SubstitutsReceptionReponse substituts(List<SubstitutVue> substituts) {
        return new SubstitutsReceptionReponse(substituts.stream().map(substitut -> new SubstitutsReceptionReponse.Substitut(
                substitut.articleId(), substitut.denreeId(), substitut.denree(), substitut.uniteId(), substitut.codeProduit(),
                substitut.format(), substitut.facteur(), substitut.prix())).toList());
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
