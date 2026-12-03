package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.CorrespondanceGroupeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouvelleCorrespondanceGroupeDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AnnuaireMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AjouterCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AjouterCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerCorrespondancesGroupeRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerCorrespondancesGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Correspondances groupe d'annuaire → rôle du tenant (DV-4.4, EF-31, ADR 0045) : effet à la connexion suivante de chaque membre. */
@RestController
@RequestMapping(CorrespondanceGroupeController.CHEMIN)
public class CorrespondanceGroupeController {

    static final String CHEMIN = RoleController.ACCES + "/annuaire/groupes";

    private final ContexteLocataire contexte;
    private final ListerCorrespondancesGroupeGestionnaire liste;
    private final AjouterCorrespondanceGestionnaire ajout;
    private final RetirerCorrespondanceGestionnaire retrait;

    public CorrespondanceGroupeController(ContexteLocataire contexte, ListerCorrespondancesGroupeGestionnaire liste,
                                          AjouterCorrespondanceGestionnaire ajout, RetirerCorrespondanceGestionnaire retrait) {
        this.contexte = contexte;
        this.liste = liste;
        this.ajout = ajout;
        this.retrait = retrait;
    }

    @GetMapping
    public PageReponse<CorrespondanceGroupeReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return AnnuaireMappeur.correspondances(liste.traiter(new ListerCorrespondancesGroupeRequete(contexte.locataireId(),
                new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> ajouter(@RequestBody NouvelleCorrespondanceGroupeDemande demande) {
        CorrespondanceGroupeId id = ajout.traiter(new AjouterCorrespondanceCommande(contexte.locataireId(), demande.groupe(),
                demande.roleId()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> retirer(@PathVariable UUID id) {
        retrait.traiter(new RetirerCorrespondanceCommande(contexte.locataireId(), new CorrespondanceGroupeId(id)));
        return ResponseEntity.noContent().build();
    }
}
