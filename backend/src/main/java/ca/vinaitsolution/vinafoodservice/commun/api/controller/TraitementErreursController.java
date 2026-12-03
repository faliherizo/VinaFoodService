package ca.vinaitsolution.vinafoodservice.commun.api.controller;

import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur.Contexte;
import ca.vinaitsolution.vinafoodservice.commun.api.traducteur.ProblemeTraducteur.Erreur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AuthentificationRefusee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RefusTemporaire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Locale;
import java.util.Optional;

/**
 * Seul point de capture des erreurs HTTP (normes §3.4) : toute erreur devient un {@code application/problem+json}. Une
 * exception métier n'est jamais journalisée en ERROR (elle devient un 4xx) ; l'imprévu l'est une fois, ici, avec sa pile.
 */
@RestControllerAdvice
public class TraitementErreursController {

    static final String REQUETE_ILLISIBLE = "commun.requete.illisible";
    static final String FORMAT_INVALIDE = "commun.validation.format-invalide";
    static final String REQUIS = "commun.validation.requis";
    static final String NON_AUTHENTIFIE = "commun.securite.non-authentifie";
    static final String ACCES_REFUSE = "commun.securite.acces-refuse";
    static final String ERREUR_INTERNE = "commun.erreur-interne";
    static final String PREFIXE_HTTP = "commun.http.";
    static final String ENTETE_CORRELATION = "X-Request-Id";
    static final String AUTEUR_INCONNU = "commun.conflit.auteur-inconnu";

    private static final Logger JOURNAL = LoggerFactory.getLogger(TraitementErreursController.class);

    private final ProblemeTraducteur traducteur;
    private final MessageSource messages;
    private final ContexteLocataire locataires;
    private final AnnuaireAuteurs annuaire;

    public TraitementErreursController(MessageSource messages, ContexteLocataire locataires, AnnuaireAuteurs annuaire) {
        this.traducteur = new ProblemeTraducteur(messages);
        this.messages = messages;
        this.locataires = locataires;
        this.annuaire = annuaire;
    }

    @ExceptionHandler(ValidationEchouee.class)
    ResponseEntity<ProblemDetail> validation(ValidationEchouee exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.BAD_REQUEST, new Erreur(exception.code(), exception.erreurs()),
                contexte(reponse));
    }

    @ExceptionHandler(RessourceIntrouvable.class)
    ResponseEntity<ProblemDetail> introuvable(RessourceIntrouvable exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.NOT_FOUND, Erreur.simple(exception.code()), contexte(reponse));
    }

    @ExceptionHandler(ConflitMetier.class)
    ResponseEntity<ProblemDetail> conflit(ConflitMetier exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.CONFLICT, Erreur.simple(exception.code()), contexte(reponse));
    }

    /**
     * Édition concurrente (EF-03, ADR 0040) : nomme l'auteur de la version courante et son instant, rien d'autre (ni sujet, ni
     * contenu, ni numéro de version) ; le client relit la ressource pour comparer.
     */
    @ExceptionHandler(ModificationConcurrente.class)
    ResponseEntity<ProblemDetail> modificationConcurrente(ModificationConcurrente exception, HttpServletResponse reponse) {
        Contexte contexte = contexte(reponse);
        ResponseEntity<ProblemDetail> probleme = traducteur.probleme(HttpStatus.CONFLICT, Erreur.simple(exception.code()), contexte);
        probleme.getBody().setProperty("auteur", auteur(exception, contexte.langue()));
        probleme.getBody().setProperty("modifieLe", exception.modifieLe().toString());
        return probleme;
    }

    @ExceptionHandler(VersionRequise.class)
    ResponseEntity<ProblemDetail> versionRequise(VersionRequise exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.PRECONDITION_REQUIRED, Erreur.simple(exception.code()), contexte(reponse));
    }

    @ExceptionHandler(RegleMetierViolee.class)
    ResponseEntity<ProblemDetail> regleViolee(RegleMetierViolee exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.UNPROCESSABLE_CONTENT, Erreur.simple(exception.code()), contexte(reponse));
    }

    /** Identité établie mais condition non remplie (second facteur à enrôler, ADR 0045) : 403 à code stable. */
    @ExceptionHandler(AccesInterdit.class)
    ResponseEntity<ProblemDetail> accesInterdit(AccesInterdit exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.FORBIDDEN, Erreur.simple(exception.code()), contexte(reponse));
    }

    /** Identifiants refusés (connexion locale, ADR 0039) : 401 à code stable, sans indiquer lequel était faux. */
    @ExceptionHandler(AuthentificationRefusee.class)
    ResponseEntity<ProblemDetail> authentificationRefusee(AuthentificationRefusee exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.UNAUTHORIZED, Erreur.simple(exception.code()), contexte(reponse));
    }

    /** Débit dépassé (429) ou capacité saturée (503) : code stable et {@code Retry-After}, sans rien dire de la cible visée. */
    @ExceptionHandler(RefusTemporaire.class)
    ResponseEntity<ProblemDetail> refusTemporaire(RefusTemporaire exception, HttpServletResponse reponse) {
        HttpStatus statut = exception instanceof DebitDepasse ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.SERVICE_UNAVAILABLE;
        ResponseEntity<ProblemDetail> probleme = traducteur.probleme(statut, Erreur.simple(exception.code()), contexte(reponse));
        return ResponseEntity.status(probleme.getStatusCode()).headers(probleme.getHeaders())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(exception.secondesAvantReprise())).body(probleme.getBody());
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> nonAuthentifie(AuthenticationException exception, HttpServletResponse reponse) {
        ResponseEntity<ProblemDetail> probleme = traducteur.probleme(HttpStatus.UNAUTHORIZED,
                Erreur.simple(NON_AUTHENTIFIE), contexte(reponse));
        return ResponseEntity.status(probleme.getStatusCode()).headers(probleme.getHeaders())
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").body(probleme.getBody());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> accesRefuse(AccessDeniedException exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.FORBIDDEN, Erreur.simple(ACCES_REFUSE), contexte(reponse));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> requeteIllisible(HttpMessageNotReadableException exception,
                                                   HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.BAD_REQUEST, Erreur.simple(REQUETE_ILLISIBLE), contexte(reponse));
    }

    /**
     * Chaîne de requête mal formée (ex. paramètre sans nom « ?=x ») refusée par Tomcat, ou requête piégée refusée par le pare-feu
     * (ex. caractère nul dans un paramètre) : 400, pas 500.
     */
    @ExceptionHandler({InvalidParameterException.class, RequestRejectedException.class})
    ResponseEntity<ProblemDetail> parametresIllisibles(RuntimeException exception, HttpServletResponse reponse) {
        return traducteur.probleme(HttpStatus.BAD_REQUEST, Erreur.simple(REQUETE_ILLISIBLE), contexte(reponse));
    }

    /** Paramètre de requête obligatoire absent : refusé sur son champ (défaut D-02), comme toute validation. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ProblemDetail> parametreAbsent(MissingServletRequestParameterException exception, HttpServletResponse reponse) {
        Erreur erreur = new Erreur(ValidationEchouee.CODE, ValidationEchouee.surLeChamp(exception.getParameterName(), REQUIS).erreurs());
        return traducteur.probleme(HttpStatus.BAD_REQUEST, erreur, contexte(reponse));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> parametreInvalide(MethodArgumentTypeMismatchException exception,
                                                    HttpServletResponse reponse) {
        Erreur erreur = new Erreur(ValidationEchouee.CODE,
                ValidationEchouee.surLeChamp(exception.getName(), FORMAT_INVALIDE).erreurs());
        return traducteur.probleme(HttpStatus.BAD_REQUEST, erreur, contexte(reponse));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> autre(Exception exception, HttpServletResponse reponse) {
        if (exception instanceof ErrorResponse erreurHttp) {
            HttpStatus statut = HttpStatus.valueOf(erreurHttp.getStatusCode().value());
            return traducteur.probleme(statut, Erreur.simple(PREFIXE_HTTP + statut.value()), contexte(reponse));
        }
        JOURNAL.error("Erreur non prévue", exception);
        return traducteur.probleme(HttpStatus.INTERNAL_SERVER_ERROR, Erreur.simple(ERREUR_INTERNE), contexte(reponse));
    }

    private String auteur(ModificationConcurrente conflit, Locale langue) {
        return conflit.sujetAuteur().flatMap(sujet -> annuaire.nomAffiche(locataires.locataireId(), new Acteur(sujet)))
                .orElseGet(() -> messages.getMessage(AUTEUR_INCONNU, null, AUTEUR_INCONNU, langue));
    }

    private static Contexte contexte(HttpServletResponse reponse) {
        return new Contexte(LocaleContextHolder.getLocale(),
                Optional.ofNullable(reponse.getHeader(ENTETE_CORRELATION)));
    }
}
