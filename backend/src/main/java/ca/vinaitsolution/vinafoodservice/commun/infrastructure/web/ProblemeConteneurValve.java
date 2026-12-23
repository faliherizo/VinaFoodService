package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;
import org.apache.coyote.ActionCode;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Rendu des erreurs que Tomcat produit sans passer par l'application (requête dont la ligne ou les en-têtes dépassent la limite,
 * requête mal formée) : corps RFC 9457 au lieu de la page HTML du conteneur (écart E-19). Même {@code type}, {@code title} traduit et
 * {@code code} que les erreurs de l'API ; ni message technique, ni version du serveur.
 */
public class ProblemeConteneurValve extends ErrorReportValve {

    static final String REQUETE_ILLISIBLE = "commun.requete.illisible";
    static final String ERREUR_INTERNE = "commun.erreur-interne";
    static final String PREFIXE_HTTP = "commun.http.";
    private static final String PREFIXE_TYPE = "urn:vinafood:probleme:";

    private final MessageSource messages;
    private final LocaleResolver langues;
    private final JsonMapper json;

    public ProblemeConteneurValve(MessageSource messages, LocaleResolver langues, JsonMapper json) {
        this.messages = messages;
        this.langues = langues;
        this.json = json;
    }

    @Override
    protected void report(Request requete, Response reponse, Throwable erreur) {
        if (!aRendre(reponse)) {
            return;
        }
        HttpStatus statut = HttpStatus.resolve(reponse.getStatus());
        String code = code(statut);
        Locale langue = langues.resolveLocale(requete);
        String titre = messages.getMessage(code, null, raison(statut), langue);
        byte[] corps = json.writeValueAsString(new Probleme(PREFIXE_TYPE + code, titre, reponse.getStatus(), code))
                .getBytes(StandardCharsets.UTF_8);
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        reponse.setCharacterEncoding(StandardCharsets.UTF_8.name());
        reponse.setHeader("Content-Language", langue.toLanguageTag());
        reponse.setHeader("X-Content-Type-Options", "nosniff");
        reponse.setHeader("Cache-Control", "no-store");
        try (OutputStream sortie = reponse.getOutputStream()) {
            sortie.write(corps);
        } catch (IOException | IllegalStateException interrompue) {
            // Client parti ou réponse déjà engagée : rien d'autre à rendre (même tolérance que la valve de Tomcat).
        }
    }

    /** Mêmes conditions que la valve de Tomcat : une erreur, aucun contenu déjà écrit, rendu non encore fait et écriture permise. */
    private static boolean aRendre(Response reponse) {
        if (reponse.getStatus() < HttpStatus.BAD_REQUEST.value() || reponse.getContentWritten() > 0 || !reponse.setErrorReported()) {
            return false;
        }
        AtomicBoolean ecriturePermise = new AtomicBoolean(false);
        reponse.getCoyoteResponse().action(ActionCode.IS_IO_ALLOWED, ecriturePermise);
        return ecriturePermise.get();
    }

    /** Titre de repli quand le code n'a pas de message : la raison HTTP du statut, aucune pour un statut inconnu. */
    static String raison(HttpStatus statut) {
        return statut == null ? "" : statut.getReasonPhrase();
    }

    static String code(HttpStatus statut) {
        if (statut == null || statut.is5xxServerError()) {
            return ERREUR_INTERNE;
        }
        return statut == HttpStatus.BAD_REQUEST ? REQUETE_ILLISIBLE : PREFIXE_HTTP + statut.value();
    }

    /** Corps RFC 9457 minimal. */
    record Probleme(String type, String title, int status, String code) {
    }
}
