package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Refuse en 400 une requête dont les paramètres sont illisibles (plus de 1 000 paramètres, paramètre sans nom) avant la chaîne de
 * sécurité (écart E-19). Sans lui, la première lecture d'un paramètre dans un filtre (règle d'accès conditionnée par un paramètre)
 * lève l'exception de Tomcat, que les métriques HTTP comptent en 500. Placé juste après l'observation des requêtes, pour que le refus
 * y soit compté 400, et rendu par la page d'erreur au format RFC 9457.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class ParametresRequeteFiltre extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        if (!parametresLisibles(requete)) {
            reponse.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        chaine.doFilter(requete, reponse);
    }

    private static boolean parametresLisibles(HttpServletRequest requete) {
        try {
            requete.getParameterMap();
            return true;
        } catch (InvalidParameterException illisibles) {
            return false;
        }
    }
}
