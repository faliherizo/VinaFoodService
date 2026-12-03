package ca.vinaitsolution.vinafoodservice.support;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fournisseur d'identité d'essai : clés publiées en HTTP local et jetons RS256. Sa panne se simule en l'arrêtant ; chaque instance a son
 * émetteur, comme un répertoire distinct.
 */
public final class FournisseurOidcEssai implements AutoCloseable {

    public static final String AUDIENCE = "api-essai";

    private final HttpServer serveur;
    private final RSAKey cle;
    private final AtomicInteger lectures = new AtomicInteger();
    private final String emetteur = "https://fournisseur.exemple.test/" + UUID.randomUUID() + "/v2.0";

    public FournisseurOidcEssai() {
        try {
            cle = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).algorithm(JWSAlgorithm.RS256).generate();
            serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (JOSEException | IOException panne) {
            throw new IllegalStateException(panne);
        }
        byte[] corps = new JWKSet(cle.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        serveur.createContext("/cles", echange -> {
            lectures.incrementAndGet();
            echange.getResponseHeaders().add("Content-Type", "application/json");
            echange.sendResponseHeaders(200, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        serveur.createContext("/ailleurs", echange -> {
            echange.getResponseHeaders().add("Location", adresse("/cles"));
            echange.sendResponseHeaders(302, -1);
            echange.close();
        });
        serveur.start();
    }

    public String emetteur() {
        return emetteur;
    }

    public String adresseCles() {
        return adresse("/cles");
    }

    public String adresseRedirigee() {
        return adresse("/ailleurs");
    }

    public int lectures() {
        return lectures.get();
    }

    public FournisseurIdentiteVue vue(UUID locataire) {
        return new FournisseurIdentiteVue(new LocataireId(locataire), emetteur, "client-essai", AUDIENCE, adresseCles(), "oid", "api://x/acces");
    }

    /** Revendications valides d'une personne ; à modifier avant signature. */
    public JWTClaimsSet.Builder personne(String oid) {
        Instant maintenant = Instant.now();
        return new JWTClaimsSet.Builder().issuer(emetteur).audience(AUDIENCE).subject("paire-" + oid).claim("oid", oid)
                .issueTime(Date.from(maintenant)).expirationTime(Date.from(maintenant.plus(Duration.ofMinutes(5))));
    }

    public String signer(JWTClaimsSet.Builder revendications) {
        return signer(revendications, cle.getKeyID());
    }

    public String signer(JWTClaimsSet.Builder revendications, String identifiantCle) {
        SignedJWT jeton = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(identifiantCle).build(), revendications.build());
        try {
            jeton.sign(new RSASSASigner(cle));
        } catch (JOSEException panne) {
            throw new IllegalStateException(panne);
        }
        return jeton.serialize();
    }

    @Override
    public void close() {
        serveur.stop(0);
    }

    private String adresse(String chemin) {
        return "http://127.0.0.1:" + serveur.getAddress().getPort() + chemin;
    }
}
