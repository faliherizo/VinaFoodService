package ca.vinaitsolution.vinafoodservice.retention.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.DispositionDemande;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.DispositionReponse;
import ca.vinaitsolution.vinafoodservice.retention.api.dto.IdentifiantDispositionReponse;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DemanderDispositionCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DemanderDispositionGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerDispositionsRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerDispositionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DispositionVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/** Demandes de disposition d'archives cliniques et de surveillance (MT-08 c, règle 4) : demande et liste paginée. */
@RestController
@RequestMapping(DispositionController.CHEMIN)
public class DispositionController {

    static final String CHEMIN = "/api/v1/retention/dispositions";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DemanderDispositionGestionnaire demande;
    private final ListerDispositionsGestionnaire liste;

    public DispositionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, DemanderDispositionGestionnaire demande,
                                 ListerDispositionsGestionnaire liste) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.demande = demande;
        this.liste = liste;
    }

    @PostMapping
    public ResponseEntity<IdentifiantDispositionReponse> demander(@RequestBody DispositionDemande corps) {
        DispositionId id = demande.traiter(new DemanderDispositionCommande(contexte.locataireId(), Optional.ofNullable(corps.categorie()),
                utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantDispositionReponse(id.valeur()));
    }

    @GetMapping
    public PageReponse<DispositionReponse> lister(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int taille) {
        Page<DispositionVue> lues = liste.traiter(new ListerDispositionsRequete(contexte.locataireId(), new Pagination(page, taille)));
        return new PageReponse<>(lues.elements().stream().map(DispositionController::reponse).toList(), lues.page(), lues.taille(),
                lues.total(), lues.totalPages());
    }

    private static DispositionReponse reponse(DispositionVue vue) {
        return new DispositionReponse(vue.id(), vue.categorie(), vue.famille(), vue.demande().par(), vue.demande().le(),
                vue.approbation().map(DispositionVue.Approbation::par).orElse(null),
                vue.approbation().map(DispositionVue.Approbation::le).orElse(null),
                vue.approbation().map(DispositionVue.Approbation::volume).orElse(null));
    }
}
