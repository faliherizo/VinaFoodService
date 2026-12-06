package ca.vinaitsolution.vinafoodservice.integration.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonDetailReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.AvisLivraisonReponse;
import ca.vinaitsolution.vinafoodservice.integration.api.dto.PageAvisLivraisonDemande;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.EchangesMappeur;
import ca.vinaitsolution.vinafoodservice.integration.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.AvisIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Avis de livraison reçus (EF-41), dans la portée de sites de la personne : liste filtrable par numéro de commande et fiche comparée à
 * la commande, avec écarts expliqués, qui sert au pré-remplissage de la réception (VF-10).
 */
@RestController
public class AvisLivraisonController {

    static final String AVIS = ConnecteursFournisseursController.RACINE + "/avis-livraison";

    private final ContexteLocataire contexte;
    private final ListerAvisGestionnaire lister;
    private final LireAvisGestionnaire lire;

    public AvisLivraisonController(ContexteLocataire contexte, ListerAvisGestionnaire lister, LireAvisGestionnaire lire) {
        this.contexte = contexte;
        this.lister = lister;
        this.lire = lire;
    }

    @GetMapping(AVIS)
    @Operation(operationId = "listerAvisLivraison", summary = "Avis de livraison reçus, du plus récent au plus ancien, filtrés au "
            + "besoin par numéro de commande (EF-41)")
    public PageReponse<AvisLivraisonReponse> listerAvisLivraison(@ParameterObject @ModelAttribute PageAvisLivraisonDemande demande) {
        return RepriseMappeur.page(lister.traiter(new ListerAvisRequete(contexte.locataireId(), EchangesMappeur.texte(demande.commande()),
                RepriseMappeur.pagination(demande.page(), demande.taille()))), EchangesMappeur::avis);
    }

    @GetMapping(AVIS + "/{id}")
    @Operation(operationId = "lireAvisLivraison", summary = "Avis de livraison comparé à sa commande : articles, quantités, "
            + "substitutions, écarts expliqués (EF-41)")
    public AvisLivraisonDetailReponse lireAvisLivraison(@PathVariable UUID id) {
        return lire.traiter(new LireAvisRequete(contexte.locataireId(), new AvisLivraisonId(id))).map(EchangesMappeur::detail)
                .orElseThrow(AvisIntrouvable::new);
    }
}
