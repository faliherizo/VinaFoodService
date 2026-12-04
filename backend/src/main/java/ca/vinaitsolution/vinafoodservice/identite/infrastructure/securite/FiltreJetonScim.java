package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Authentifie le client SCIM par le jeton porteur de son tenant (ADR 0111). Un jeton absent ou refusé laisse la requête anonyme : la
 * chaîne SCIM la refuse (401) sans dire pourquoi. Un tenant authentifié qui dépasse son quota reçoit 429 et {@code Retry-After} : le
 * pare-feu applicatif ne peut pas le compter, les adresses du service de provisionnement étant partagées entre clients. Le tenant
 * entre au contexte du journal, le client sous le sujet {@code scim}.
 */
public class FiltreJetonScim extends OncePerRequestFilter {

    public static final String SUJET = SujetUtilisateur.CLIENT_SCIM;
    static final String PREFIXE = "Bearer ";

    private final VerifierJetonScimGestionnaire verification;
    private final LimiteDebit limite;

    public FiltreJetonScim(VerifierJetonScimGestionnaire verification, LimiteDebit limite) {
        this.verification = Objects.requireNonNull(verification, "verification");
        this.limite = Objects.requireNonNull(limite, "limite");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        Optional<LocataireId> locataire = Optional.ofNullable(requete.getHeader(HttpHeaders.AUTHORIZATION))
                .filter(entete -> entete.regionMatches(true, 0, PREFIXE, 0, PREFIXE.length()))
                .flatMap(entete -> verification.traiter(new VerifierJetonScimRequete(entete.substring(PREFIXE.length()).strip())));
        if (locataire.isEmpty()) {
            chaine.doFilter(requete, reponse);
            return;
        }
        Optional<Duration> attente = limite.consommer(new CleDebit(CleDebit.Portee.SCIM_TENANT, locataire.get().valeur().toString()));
        if (attente.isPresent()) {
            ReponseErreurScim.tropDeRequetes(reponse, (attente.get().toMillis() + 999) / 1000);
            return;
        }
        servir(locataire.get(), requete, reponse, chaine);
    }

    private static void servir(LocataireId locataire, HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new AuthentificationScim(locataire));
        SecurityContextHolder.setContext(contexte);
        try (ContexteJournal.Portee tenant = ContexteJournal.locataire(locataire.valeur().toString());
             ContexteJournal.Portee client = ContexteJournal.utilisateur(SUJET)) {
            chaine.doFilter(requete, reponse);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
