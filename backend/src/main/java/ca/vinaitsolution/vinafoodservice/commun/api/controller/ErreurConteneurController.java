package ca.vinaitsolution.vinafoodservice.commun.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur.Contexte;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur.Erreur;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Page d'erreur du conteneur ({@code /error}, répartition ERROR seulement) au format RFC 9457 : une erreur signalée hors de Spring
 * MVC (refus d'un filtre, paramètres illisibles) reçoit le même corps que les erreurs de l'API, au lieu du JSON par défaut de Spring
 * Boot (écart E-19). Les exceptions sont journalisées par {@link TraitementErreursController}, pas ici.
 */
@RestController
public class ErreurConteneurController implements ErrorController {

    private final ProblemeTraducteur traducteur;

    public ErreurConteneurController(MessageSource messages) {
        this.traducteur = new ProblemeTraducteur(messages);
    }

    @RequestMapping("/error")
    ResponseEntity<ProblemDetail> erreur(HttpServletRequest requete, HttpServletResponse reponse) {
        HttpStatus statut = Optional.ofNullable(requete.getAttribute(RequestDispatcher.ERROR_STATUS_CODE))
                .filter(Integer.class::isInstance)
                .map(code -> HttpStatus.resolve((Integer) code))
                .orElse(HttpStatus.INTERNAL_SERVER_ERROR);
        Contexte contexte = new Contexte(LocaleContextHolder.getLocale(),
                Optional.ofNullable(reponse.getHeader(TraitementErreursController.ENTETE_CORRELATION)));
        return traducteur.probleme(statut, Erreur.simple(code(statut)), contexte);
    }

    static String code(HttpStatus statut) {
        if (statut.is5xxServerError()) {
            return TraitementErreursController.ERREUR_INTERNE;
        }
        return switch (statut) {
            case BAD_REQUEST -> TraitementErreursController.REQUETE_ILLISIBLE;
            case UNAUTHORIZED -> TraitementErreursController.NON_AUTHENTIFIE;
            case FORBIDDEN -> TraitementErreursController.ACCES_REFUSE;
            default -> TraitementErreursController.PREFIXE_HTTP + statut.value();
        };
    }
}
