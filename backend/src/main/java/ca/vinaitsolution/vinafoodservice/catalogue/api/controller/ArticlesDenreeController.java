package ca.vinaitsolution.vinafoodservice.catalogue.api.controller;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.NouvelArticleDemande;
import ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur.SaisieDenreeMappeur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.AjouterArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.AjouterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleAjouteVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * Articles des fournisseurs d'une denrée (EF-29), sur la version lue de la denrée : l'ajout rend l'identifiant de l'article,
 * {@code Location} désigne la fiche de la denrée (seule ressource lisible) et {@code ETag} sa nouvelle version.
 */
@RestController
public class ArticlesDenreeController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AjouterArticleGestionnaire ajout;
    private final RetirerArticleGestionnaire retrait;

    public ArticlesDenreeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, AjouterArticleGestionnaire ajout,
                                    RetirerArticleGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.ajout = ajout;
        this.retrait = retrait;
    }

    @PostMapping(EditionDenreeController.DENREE + "/articles")
    @Operation(operationId = "ajouterArticle", summary = "Nouvel article d'un fournisseur pour la denrée, sur la version lue (EF-29)")
    public ResponseEntity<IdentifiantCreeReponse> ajouterArticle(@PathVariable UUID id,
                                                                 @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                         required = true, description = EditionDenreeController.VERSION_LUE)
                                                                 @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                                 String siCorrespond,
                                                                 @RequestBody NouvelArticleDemande demande) {
        ArticleAjouteVue article = ajout.traiter(new AjouterArticleCommande(contexte.locataireId(), new DenreeId(id),
                SaisieDenreeMappeur.article(demande), EditionDenreeController.versionLue(siCorrespond), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(DenreesController.DENREES + "/" + id))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(article.version())))
                .body(new IdentifiantCreeReponse(article.id()));
    }

    @PostMapping(EditionDenreeController.DENREE + "/articles/{articleId}/retrait")
    @Operation(operationId = "retirerArticle", summary = "Retrait d'un article de la denrée, sur la version lue (EF-29)")
    public ResponseEntity<Void> retirerArticle(@PathVariable UUID id, @PathVariable UUID articleId,
                                               @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                       description = EditionDenreeController.VERSION_LUE)
                                               @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        return EditionDenreeController.enregistree(retrait.traiter(new RetirerArticleCommande(contexte.locataireId(), new DenreeId(id),
                new ArticleId(articleId), EditionDenreeController.versionLue(siCorrespond), utilisateur.acteur())));
    }
}
