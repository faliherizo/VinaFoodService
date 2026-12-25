package ca.vinaitsolution.vinafoodservice.approvisionnement.api.controller;

import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandePrepareeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandesDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.CommandeReponse;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto.NouvelleCommandeDemande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.api.mappeur.ApprovisionnementMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.PreparerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PreparerCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerCommandesRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire.ListerCommandesGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandePrepareeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Commandes aux fournisseurs (EF-36) : liste paginée et préparation à partir des besoins calculés. */
@RestController
@RequestMapping(CommandesController.CHEMIN)
public class CommandesController {

    static final String CHEMIN = "/api/v1/approvisionnement/commandes";
    static final String COMMANDE = CHEMIN + "/{id}";
    static final String SITE_REQUIS = "approvisionnement.commande.site-requis";
    static final String VERSION_LUE = "Version lue de la commande (ETag de sa lecture)";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerCommandesGestionnaire liste;
    private final PreparerCommandeGestionnaire preparation;

    public CommandesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerCommandesGestionnaire liste,
                               PreparerCommandeGestionnaire preparation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.preparation = preparation;
    }

    @GetMapping
    @Operation(operationId = "listerCommandes", summary = "Commandes visibles, filtrées par site, fournisseur, état et statut, paginées")
    public PageReponse<CommandeReponse> listerCommandes(@ParameterObject @ModelAttribute CommandesDemande demande) {
        CriteresCommandes.Filtres filtres = new CriteresCommandes.Filtres(Optional.ofNullable(demande.siteId()).map(SiteId::new),
                Optional.ofNullable(demande.fournisseurId()).map(FournisseurId::new),
                Optional.ofNullable(demande.etat()).map(Set::of).orElse(Set.of()), Optional.ofNullable(demande.statut()));
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        return ApprovisionnementMappeur.commandes(liste.traiter(new ListerCommandesRequete(contexte.locataireId(), filtres, pagination)));
    }

    @PostMapping
    @Operation(operationId = "preparerCommande", summary = "Prépare une commande au fournisseur à partir des besoins calculés du site")
    public ResponseEntity<CommandePrepareeReponse> preparerCommande(@RequestBody NouvelleCommandeDemande demande) {
        CommandePrepareeVue preparee = preparation.traiter(new PreparerCommandeCommande(contexte.locataireId(),
                new SiteId(Optional.ofNullable(demande.siteId()).orElseThrow(() -> ValidationEchouee.surLeChamp("siteId", SITE_REQUIS))),
                new PreparerCommandeCommande.Demande(Optional.ofNullable(demande.fournisseurId()).map(FournisseurId::new), demande.du(),
                        demande.au(), Optional.ofNullable(demande.livraisonLe())), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + preparee.id()))
                .header(HttpHeaders.ETAG, VersionTraducteur.etiquette(new VersionAgregat(preparee.version())))
                .body(new CommandePrepareeReponse(preparee.id(), preparee.numero()));
    }
}
