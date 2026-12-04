package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimGroupeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimListeReponse;
import ca.vinaitsolution.vinafoodservice.identite.api.mappeur.ScimMappeur;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireGroupeProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerGroupesProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerGroupesProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/** Lecture des groupes provisionnés (SCIM 2.0 {@code GET /Groups}) : par identifiant, ou filtrée par égalité et paginée. */
@RestController
@RequestMapping(value = ScimMappeur.GROUPES, produces = ScimUtilisateursController.SCIM_JSON)
public class ScimLectureGroupesController {

    static final Set<String> FILTRABLES = Set.of(NomGroupe.CHAMP, IdentifiantExterneScim.CHAMP);

    private final LireGroupeProvisionneGestionnaire lecture;
    private final ListerGroupesProvisionnesGestionnaire liste;

    public ScimLectureGroupesController(LireGroupeProvisionneGestionnaire lecture, ListerGroupesProvisionnesGestionnaire liste) {
        this.lecture = lecture;
        this.liste = liste;
    }

    @GetMapping("/{id}")
    public ScimGroupeReponse lire(@AuthenticationPrincipal LocataireId locataire, @PathVariable String id) {
        return ScimMappeur.identifiant(id).map(GroupeProvisionneId::new)
                .flatMap(groupe -> lecture.traiter(new LireGroupeProvisionneRequete(locataire, groupe)))
                .map(ScimMappeur::groupe).orElseThrow(GroupeProvisionneIntrouvable::new);
    }

    @GetMapping
    public ScimListeReponse<ScimGroupeReponse> lister(@AuthenticationPrincipal LocataireId locataire,
                                                      @RequestParam(required = false) String filter,
                                                      @RequestParam(required = false) Integer startIndex,
                                                      @RequestParam(required = false) Integer count) {
        return ScimMappeur.liste(liste.traiter(new ListerGroupesProvisionnesRequete(locataire,
                ScimMappeur.criteres(filter, startIndex, count, FILTRABLES))), ScimMappeur::groupe);
    }
}
