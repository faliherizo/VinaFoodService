package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LotDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LotReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LotsDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.LotsMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.InscrireLotCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.InscrireLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LotsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.LotsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Lots et péremption d'un site (VF-12, EF-34) : lecture par péremption, lots à échéance, inscription d'un stock présent ; 404 hors portée. */
@RestController
public class LotsInventaireController {

    static final String LOTS = SiteInventaireController.SITE + "/lots";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LotsSiteGestionnaire lecture;
    private final InscrireLotGestionnaire inscription;

    public LotsInventaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LotsSiteGestionnaire lecture,
                                    InscrireLotGestionnaire inscription) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.inscription = inscription;
    }

    @GetMapping(LOTS)
    @Operation(operationId = "listerLotsInventaire", summary = "Lots d'un site par péremption ; « aEcheance » : ceux qui approchent de leur échéance ; « numero » : "
            + "ceux dont le numéro de lot du fournisseur contient ce texte (rappel)")
    public PageReponse<LotReponse> lots(@PathVariable UUID siteId, @ParameterObject @ModelAttribute LotsDemande demande) {
        return InventaireMappeur.page(lecture.traiter(new LotsSiteRequete(contexte.locataireId(), new SiteId(siteId),
                new LotsSiteRequete.Filtre(Optional.ofNullable(demande.denreeId()).map(DenreeId::new),
                        Boolean.TRUE.equals(demande.aEcheance()), Optional.ofNullable(demande.numero())), InventaireMappeur.pagination(demande.page(), demande.taille()))),
                LotsMappeur::lot);
    }

    @PostMapping(LOTS)
    @Operation(operationId = "inscrireLotInventaire", summary = "Inscrit en lot une partie du stock présent hors lot (péremption exigée)")
    public ResponseEntity<IdentifiantCreeReponse> inscrire(@PathVariable UUID siteId, @RequestBody LotDemande demande) {
        LotId id = inscription.traiter(new InscrireLotCommande(contexte.locataireId(), new SiteId(siteId), new InscrireLotCommande.Saisie(
                Optional.ofNullable(demande.denreeId()).map(DenreeId::new), new QuantiteSaisie(Optional.ofNullable(demande.quantite()),
                Optional.ofNullable(demande.uniteId()).map(UniteId::new)), Optional.ofNullable(demande.peremption()),
                Optional.ofNullable(demande.numero()), Optional.ofNullable(demande.lieuId()).map(LieuId::new)), utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
