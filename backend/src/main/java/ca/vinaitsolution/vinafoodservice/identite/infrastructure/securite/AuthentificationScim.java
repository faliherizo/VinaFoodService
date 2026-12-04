package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Objects;

/**
 * Client SCIM authentifié par le jeton de son tenant (ADR 0111) : le principal est le tenant ; sa seule autorité n'est pas une
 * permission du catalogue et n'ouvre que {@code /scim/v2/**}.
 */
public class AuthentificationScim extends AbstractAuthenticationToken {

    private final LocataireId locataire;

    public AuthentificationScim(LocataireId locataire) {
        super(List.of(new SimpleGrantedAuthority(ReglesAccesScim.AUTORITE)));
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public LocataireId getPrincipal() {
        return locataire;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof AuthentificationScim scim && scim.locataire.equals(locataire);
    }

    @Override
    public int hashCode() {
        return locataire.hashCode();
    }
}
