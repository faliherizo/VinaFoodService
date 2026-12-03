package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.NouvelUtilisateurDemande;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.UtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.AccesMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DesactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.InscrireUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ChangerEtatUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InscrireUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerUtilisateursRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerUtilisateursGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Utilisateurs du tenant : liste paginée, inscription, désactivation et réactivation (MT-07). */
@RestController
@RequestMapping(UtilisateurController.CHEMIN)
public class UtilisateurController {

    static final String CHEMIN = RoleController.ACCES + "/utilisateurs";

    private final ContexteLocataire contexte;
    private final InscrireUtilisateurGestionnaire inscription;
    private final ChangerEtatUtilisateurGestionnaire etat;
    private final ListerUtilisateursGestionnaire liste;

    public UtilisateurController(ContexteLocataire contexte, InscrireUtilisateurGestionnaire inscription,
                                 ChangerEtatUtilisateurGestionnaire etat, ListerUtilisateursGestionnaire liste) {
        this.contexte = contexte;
        this.inscription = inscription;
        this.etat = etat;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<UtilisateurReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return AccesMappeur.utilisateurs(liste.traiter(new ListerUtilisateursRequete(contexte.locataireId(),
                new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> inscrire(@RequestBody NouvelUtilisateurDemande demande) {
        UtilisateurId id = inscription.traiter(new InscrireUtilisateurCommande(contexte.locataireId(), demande.sujet(),
                demande.nomAffiche()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping("/{id}/desactivation")
    public ResponseEntity<Void> desactiver(@PathVariable UUID id) {
        etat.traiter(new DesactiverUtilisateurCommande(contexte.locataireId(), new UtilisateurId(id)));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivation")
    public ResponseEntity<Void> reactiver(@PathVariable UUID id) {
        etat.traiter(new ReactiverUtilisateurCommande(contexte.locataireId(), new UtilisateurId(id)));
        return ResponseEntity.noContent().build();
    }
}
