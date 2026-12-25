package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.AttestationReceptionDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ConstatReceptionDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.NouvelleReceptionDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionCommenceeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.ReceptionDetailReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SoldeReliquatDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.SubstitutionReceptionDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ReceptionMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AttesterReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.CommencerReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.SolderReliquatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConstaterArticleCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AttesterReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.CommencerReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.ConstaterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.SolderReliquatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.LireReceptionGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionCommenceeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/**
 * Réception d'une commande envoyée (EF-39 à EF-42 ; ADR 0130) : lecture (version en {@code ETag}), commencement avec le bon de
 * livraison (ou de la livraison suivante du reliquat), constat de chaque article, attestation et solde du reliquat (VF-91), ces trois
 * derniers sous {@code If-Match}.
 */
@RestController
public class ReceptionCommandeController {

    static final String RECEPTION = CommandesController.COMMANDE + "/reception";
    private static final String VERSION_LUE = "Version lue de la réception (ETag de sa lecture)";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireReceptionGestionnaire lecture;
    private final Ecritures ecritures;

    /** Gestionnaires des écritures de la réception (composant, l'assemblage du module ne connaissant pas l'API). */
    @Component
    public record Ecritures(CommencerReceptionGestionnaire commencement, ConstaterArticleGestionnaire constat,
                            AttesterReceptionGestionnaire attestation, SolderReliquatGestionnaire solde) {
    }

    public ReceptionCommandeController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireReceptionGestionnaire lecture,
                                       Ecritures ecritures) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.ecritures = ecritures;
    }

    @GetMapping(RECEPTION)
    @Operation(operationId = "lireReception", summary = "Réception d'une commande envoyée ; la version est rendue en ETag")
    public ResponseEntity<ReceptionDetailReponse> lireReception(@PathVariable UUID id) {
        ReceptionDetailReponse reception = lecture.traiter(new LireReceptionRequete(contexte.locataireId(), new CommandeId(id)))
                .map(ReceptionMappeur::detail).orElseThrow(ReceptionIntrouvable::new);
        return ResponseEntity.ok().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(reception.version())))
                .body(reception);
    }

    @PostMapping(RECEPTION)
    @Operation(operationId = "commencerReception", summary = "Commence la réception d'une commande envoyée avec son bon de livraison")
    public ResponseEntity<ReceptionCommenceeReponse> commencerReception(@PathVariable UUID id, @RequestBody NouvelleReceptionDemande demande) {
        ReceptionCommenceeVue commencee = ecritures.commencement().traiter(new CommencerReceptionCommande(contexte.locataireId(),
                new CommandeId(id), new CommencerReceptionCommande.Bon(Optional.ofNullable(demande.numeroBonLivraison()),
                Optional.ofNullable(demande.livreeLe())), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CommandesController.CHEMIN + "/" + id + "/reception"))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(commencee.version())))
                .body(new ReceptionCommenceeReponse(commencee.id()));
    }

    @PutMapping(RECEPTION + "/lignes/{denreeId}")
    @Operation(operationId = "constaterArticle", summary = "Constate un article livré (quantité, qualité, substitution, péremption)")
    public ResponseEntity<Void> constaterArticle(@PathVariable UUID id, @PathVariable UUID denreeId,
                                                 @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                         description = VERSION_LUE)
                                                 // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                 @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                 @RequestBody ConstatReceptionDemande demande) {
        ConstaterArticleCommande.Article article = new ConstaterArticleCommande.Article(contexte.locataireId(), new CommandeId(id),
                new DenreeId(denreeId));
        return version(ecritures.constat().traiter(new ConstaterArticleCommande(article, saisie(demande),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())).version());
    }

    @PostMapping(RECEPTION + "/reliquat/solde")
    @Operation(operationId = "solderReliquat", summary = "Solde le reliquat attendu de la commande, avec un motif (VF-91)")
    public ResponseEntity<Void> solderReliquat(@PathVariable UUID id,
                                               @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                       description = VERSION_LUE)
                                               // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                               @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                               @RequestBody SoldeReliquatDemande demande) {
        return version(ecritures.solde().traiter(new SolderReliquatCommande(contexte.locataireId(), new CommandeId(id),
                Optional.ofNullable(demande.motif()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur())).version());
    }

    @PostMapping(RECEPTION + "/attestation")
    @Operation(operationId = "attesterReception",
            summary = "Atteste la réception : met en inventaire ce qui est gardé et demande le remboursement des retours")
    public ResponseEntity<Void> attesterReception(@PathVariable UUID id,
                                                  @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                          description = VERSION_LUE)
                                                  // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                                  @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                                  @RequestBody AttestationReceptionDemande demande) {
        return version(ecritures.attestation().traiter(new AttesterReceptionCommande(contexte.locataireId(), new CommandeId(id),
                Boolean.TRUE.equals(demande.atteste()), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur(), Boolean.TRUE.equals(demande.reliquatAttendu()))).version());
    }

    private static ConstaterArticleCommande.Saisie saisie(ConstatReceptionDemande demande) {
        ConstaterArticleCommande.Qualite qualite = new ConstaterArticleCommande.Qualite(!Boolean.FALSE.equals(demande.estConforme()),
                Optional.ofNullable(demande.motifRetourId()).map(MotifRetourId::new), Optional.ofNullable(demande.quantiteRetournee()));
        return new ConstaterArticleCommande.Saisie(Optional.ofNullable(demande.quantiteLivree()), qualite,
                Optional.ofNullable(demande.substitution()).map(ReceptionCommandeController::substitution),
                new ConstaterArticleCommande.Tracabilite(Optional.ofNullable(demande.peremptionLe()),
                        Optional.ofNullable(demande.numeroLot()), Optional.ofNullable(demande.lieuStockageId()).map(LieuStockageId::new)));
    }

    private static ConstaterArticleCommande.SaisieSubstitution substitution(SubstitutionReceptionDemande substitution) {
        return new ConstaterArticleCommande.SaisieSubstitution(Optional.ofNullable(substitution.description()),
                Optional.ofNullable(substitution.prix()), Boolean.TRUE.equals(substitution.estAcceptee()),
                Optional.ofNullable(substitution.denreeId()).map(DenreeId::new), Optional.ofNullable(substitution.articleId()).map(ArticleId::new));
    }

    private static ResponseEntity<Void> version(long version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(version))).build();
    }
}
