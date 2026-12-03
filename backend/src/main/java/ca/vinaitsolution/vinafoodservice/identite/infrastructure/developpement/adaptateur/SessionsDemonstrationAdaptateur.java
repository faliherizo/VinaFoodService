package ca.vinaitsolution.vinafoodservice.identite.infrastructure.developpement.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SessionsDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProfilDemonstrationVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionDemonstrationVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesConnexionDemonstration.Profil;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Jetons HS256 signés avec le secret de développement que le décodeur local accepte (ADR 0018) : même forme que ceux de
 * {@code outils/jeton-dev.sh}. Un jeton de tenant ne porte que l'identité ; seul un jeton de plateforme porte ses permissions.
 */
@Profile({"local", "test"})
public class SessionsDemonstrationAdaptateur implements SessionsDemonstration {

    static final String PLATEFORME = "plateforme";
    static final String LOCATAIRE = "locataire";

    private final ProprietesConnexionDemonstration proprietes;
    private final JwtEncoder encodeur;
    private final Horloge horloge;

    public SessionsDemonstrationAdaptateur(ProprietesConnexionDemonstration proprietes, String secret, Horloge horloge) {
        this.proprietes = proprietes;
        this.encodeur = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256")));
        this.horloge = horloge;
    }

    @Override
    public List<ProfilDemonstrationVue> profils() {
        return proprietes.profils().stream()
                .map(profil -> new ProfilDemonstrationVue(profil.code(), profil.libelles(), profil.estPlateforme() ? PLATEFORME : LOCATAIRE))
                .toList();
    }

    @Override
    public Optional<SessionDemonstrationVue> ouvrir(String code) {
        return proprietes.profils().stream().filter(profil -> profil.code().equals(code)).findFirst().map(this::signer);
    }

    private SessionDemonstrationVue signer(Profil profil) {
        Instant maintenant = horloge.maintenant();
        Instant expiration = maintenant.plus(proprietes.duree());
        JwtClaimsSet.Builder revendications = JwtClaimsSet.builder().subject(profil.sujet()).issuedAt(maintenant).expiresAt(expiration);
        if (profil.estPlateforme()) {
            revendications.claim("portee", PLATEFORME).claim("permissions", profil.permissionsPlateforme());
        } else {
            revendications.claim(LOCATAIRE, profil.locataire());
        }
        String jeton = encodeur.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(),
                revendications.build())).getTokenValue();
        return new SessionDemonstrationVue(jeton, expiration);
    }
}
