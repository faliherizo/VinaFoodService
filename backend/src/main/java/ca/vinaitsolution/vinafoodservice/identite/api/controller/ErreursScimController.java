package ca.vinaitsolution.vinafoodservice.identite.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimErreurReponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Erreurs du point SCIM au format RFC 7644 §3.12, que lit le client de provisionnement ({@code status}, {@code scimType}) ; le code
 * stable de la plateforme va dans {@code detail}. Restreint aux contrôleurs SCIM, avant l'avis commun ; ne journalise rien : une
 * erreur métier n'est pas un incident, et l'imprévu reste à {@code TraitementErreursController}.
 */
@RestControllerAdvice(assignableTypes = {ScimUtilisateursController.class, ScimLectureUtilisateursController.class,
        ScimGroupesController.class, ScimLectureGroupesController.class, ScimConfigurationController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ErreursScimController {

    static final String SCHEMA = "urn:ietf:params:scim:api:messages:2.0:Error";
    static final MediaType SCIM_JSON = MediaType.parseMediaType(ScimUtilisateursController.SCIM_JSON);

    @ExceptionHandler(ValidationEchouee.class)
    ResponseEntity<ScimErreurReponse> validation(ValidationEchouee exception) {
        String code = exception.erreurs().stream().findFirst().map(ErreurChamp::code).orElse(exception.code());
        String type = exception.erreurs().stream().anyMatch(erreur -> erreur.champ().equals("filter")) ? "invalidFilter" : "invalidValue";
        return erreur(HttpStatus.BAD_REQUEST, type, code);
    }

    @ExceptionHandler(RessourceIntrouvable.class)
    ResponseEntity<ScimErreurReponse> introuvable(RessourceIntrouvable exception) {
        return erreur(HttpStatus.NOT_FOUND, null, exception.code());
    }

    @ExceptionHandler(ConflitMetier.class)
    ResponseEntity<ScimErreurReponse> conflit(ConflitMetier exception) {
        return erreur(HttpStatus.CONFLICT, "uniqueness", exception.code());
    }

    /** Règle métier (fournisseur absent, groupe trop grand) : SCIM n'a pas de 422, la requête est refusée comme invalide. */
    @ExceptionHandler(RegleMetierViolee.class)
    ResponseEntity<ScimErreurReponse> regle(RegleMetierViolee exception) {
        return erreur(HttpStatus.BAD_REQUEST, "invalidValue", exception.code());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ScimErreurReponse> illisible(HttpMessageNotReadableException exception) {
        return erreur(HttpStatus.BAD_REQUEST, "invalidSyntax", "commun.requete.illisible");
    }

    private static ResponseEntity<ScimErreurReponse> erreur(HttpStatus statut, String type, String code) {
        return ResponseEntity.status(statut).contentType(SCIM_JSON)
                .body(new ScimErreurReponse(List.of(SCHEMA), String.valueOf(statut.value()), type, code));
    }
}
