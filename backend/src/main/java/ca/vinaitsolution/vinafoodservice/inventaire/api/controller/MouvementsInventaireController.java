package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.AjustementDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.MouvementReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.MouvementsDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur.InventaireMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.AjusterInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.AjusterInventaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.MouvementsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire.MouvementsSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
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

/** Journal des mouvements d'un site (ajout seul, EF-33) : lecture paginée et ajustement motivé. */
@RestController
public class MouvementsInventaireController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final MouvementsSiteGestionnaire mouvements;
    private final AjusterInventaireGestionnaire ajustement;

    public MouvementsInventaireController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, MouvementsSiteGestionnaire mouvements,
                                          AjusterInventaireGestionnaire ajustement) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.mouvements = mouvements;
        this.ajustement = ajustement;
    }

    @GetMapping(SiteInventaireController.SITE + "/mouvements")
    @Operation(operationId = "listerMouvementsInventaire", summary = "Mouvements d'un site, du plus récent, filtrés par denrée et par jours")
    public PageReponse<MouvementReponse> mouvements(@PathVariable UUID siteId, @ParameterObject @ModelAttribute MouvementsDemande demande) {
        return InventaireMappeur.page(mouvements.traiter(new MouvementsSiteRequete(contexte.locataireId(), new SiteId(siteId),
                new MouvementsSiteRequete.Filtre(Optional.ofNullable(demande.denreeId()).map(DenreeId::new),
                        Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au())),
                InventaireMappeur.pagination(demande.page(), demande.taille()))), InventaireMappeur::mouvement);
    }

    @PostMapping(SiteInventaireController.SITE + "/ajustements")
    @Operation(operationId = "ajusterInventaire", summary = "Ajustement motivé : un mouvement de plus, jamais une réécriture")
    public ResponseEntity<IdentifiantCreeReponse> ajuster(@PathVariable UUID siteId, @RequestBody AjustementDemande demande) {
        MouvementId id = ajustement.traiter(new AjusterInventaireCommande(contexte.locataireId(), new SiteId(siteId),
                new AjusterInventaireCommande.Saisie(Optional.ofNullable(demande.denreeId()).map(DenreeId::new),
                        new QuantiteSaisie(Optional.ofNullable(demande.quantite()), Optional.ofNullable(demande.uniteId()).map(UniteId::new)),
                        Optional.ofNullable(demande.motifId()).map(MotifId::new), Optional.ofNullable(demande.commentaire())),
                utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
