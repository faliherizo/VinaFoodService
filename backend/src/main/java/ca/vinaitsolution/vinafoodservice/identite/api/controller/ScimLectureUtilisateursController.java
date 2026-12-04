package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimListeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimUtilisateurReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireUtilisateurProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerUtilisateursProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerUtilisateursProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/** Lecture des comptes provisionnés (SCIM 2.0 {@code GET /Users}) : par identifiant, ou filtrée par égalité et paginée. */
@RestController
@RequestMapping(value = ScimMappeur.UTILISATEURS, produces = ScimUtilisateursController.SCIM_JSON)
public class ScimLectureUtilisateursController {

    static final Set<String> FILTRABLES = Set.of(NomUtilisateurScim.CHAMP, IdentifiantExterneScim.CHAMP);

    private final LireUtilisateurProvisionneGestionnaire lecture;
    private final ListerUtilisateursProvisionnesGestionnaire liste;

    public ScimLectureUtilisateursController(LireUtilisateurProvisionneGestionnaire lecture,
                                             ListerUtilisateursProvisionnesGestionnaire liste) {
        this.lecture = lecture;
        this.liste = liste;
    }

    @GetMapping("/{id}")
    public ScimUtilisateurReponse lire(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id) {
        return ScimUtilisateursController.identifiantLu(id)
                .flatMap(utilisateur -> lecture.traiter(new LireUtilisateurProvisionneRequete(locataire, utilisateur)))
                .map(ScimMappeur::utilisateur).orElseThrow(CompteProvisionneIntrouvable::new);
    }

    @GetMapping
    public ScimListeReponse<ScimUtilisateurReponse> lister(@AuthenticationPrincipal LocataireId locataire,
                                                           @RequestParam(required = false) String filter,
                                                           @RequestParam(required = false) Integer startIndex,
                                                           @RequestParam(required = false) Integer count) {
        return ScimMappeur.liste(liste.traiter(new ListerUtilisateursProvisionnesRequete(locataire,
                ScimMappeur.criteres(filter, startIndex, count, FILTRABLES))), ScimMappeur::utilisateur);
    }
}
