package ca.vinaitsolution.vinafoodservice.inventaire.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.CongelationDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.RetraitCongelationDemande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CongelerCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.RetirerCongelationCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.CongelerGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.RetirerCongelationGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Écritures du registre de congélation (VF-12, EF-44) : inscription, retrait d'un surplus congelé ; 404 hors portée. */
@RestController
public class CongelationsController {

    static final String CONGELATIONS = SiteInventaireController.SITE + "/congelations";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CongelerGestionnaire congelation;
    private final RetirerCongelationGestionnaire retrait;

    public CongelationsController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CongelerGestionnaire congelation,
                                  RetirerCongelationGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.congelation = congelation;
        this.retrait = retrait;
    }

    @PostMapping(CONGELATIONS)
    @Operation(operationId = "congeler", summary = "Inscrit une congélation ; la date limite d'utilisation est calculée")
    public ResponseEntity<IdentifiantCreeReponse> congeler(@PathVariable UUID siteId, @RequestBody CongelationDemande demande) {
        CongelationId id = congelation.traiter(new CongelerCommande(contexte.locataireId(), new SiteId(siteId),
                new CongelerCommande.Produit(Optional.ofNullable(demande.surplusId()).map(SurplusId::new),
                        Optional.ofNullable(demande.denreeId()).map(DenreeId::new), Optional.ofNullable(demande.lotId()).map(LotId::new),
                        new QuantiteSaisie(Optional.ofNullable(demande.quantite()), Optional.ofNullable(demande.uniteId()).map(UniteId::new))),
                new CongelerCommande.Rangement(Optional.ofNullable(demande.congeleLe()), Optional.ofNullable(demande.dureeId()).map(DureeId::new),
                        Optional.ofNullable(demande.lieuId()).map(LieuId::new), Optional.ofNullable(demande.precision())),
                utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping(ReferencesInventaireController.INVENTAIRE + "/congelations/{congelationId}/retraits")
    @Operation(operationId = "retirerCongelation", summary = "Sort du congélateur des portions d'un surplus congelé")
    public ResponseEntity<Void> retirer(@PathVariable UUID congelationId, @RequestBody RetraitCongelationDemande demande) {
        retrait.traiter(new RetirerCongelationCommande(contexte.locataireId(), new CongelationId(congelationId),
                Optional.ofNullable(demande.quantite()), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
