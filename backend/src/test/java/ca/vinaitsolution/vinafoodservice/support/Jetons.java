package ca.vinaitsolution.vinafoodservice.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.dao.DataAccessException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Jetons HS256 signés avec le secret du profil de test : la chaîne de sécurité réelle est exercée (pas de jeton simulé).
 * Comme en production, un jeton de tenant n'apporte que l'identité : ses permissions viennent d'un rôle du tenant (MT-07).
 * L'outillage inscrit donc le tenant (MT-01) et dote le sujet du jeton d'un rôle portant exactement les permissions demandées, et
 * d'une appartenance en vigueur au donneur d'ordre (ADR 0201), sauf {@link #porteurRattache}.
 */
public final class Jetons {

    /** Fuseau des tenants inscrits par les essais : le serveur y juge les dates civiles (livraison, service, jour d'effet). */
    public static final ZoneId FUSEAU_TENANT = ZoneId.of("America/Toronto");

    static final String SECRET = "secret-de-test-vinafood-non-confidentiel-de-32-octets";
    private static final String PREFIXE_PLATEFORME = "plateforme.";
    private static final Set<Acces> EN_ATTENTE = ConcurrentHashMap.newKeySet();
    /** Début des appartenances des utilisateurs d'essai : avant toute date jouée par les essais (horloges réglables comprises). */
    private static final LocalDate DEBUT_APPARTENANCE = LocalDate.of(2000, 1, 1);

    /** Accès à préparer : tenant, sujet, permissions, portée (installation, ou tout le tenant). */
    private record Acces(UUID locataire, boolean inscrireLeTenant, List<String> permissions, Optional<UUID> installation) {

        String sujet() {
            return Jetons.sujet(permissions, installation);
        }
    }

    private Jetons() {
    }

    /** Jeton d'un utilisateur d'un tenant inscrit et actif, doté des permissions demandées sur tout le tenant. */
    public static String porteur(UUID locataire, String... permissions) {
        return preparer(new Acces(locataire, true, List.of(permissions), Optional.empty()));
    }

    /** Jeton du même utilisateur que {@link #porteur}, dont la session porte ces preuves d'authentification ({@code amr}, ADR 0111). */
    public static String porteurAvecPreuves(UUID locataire, List<String> preuves, String... permissions) {
        Acces acces = new Acces(locataire, true, List.of(permissions), Optional.empty());
        preparer(acces);
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject(acces.sujet()).claim("locataire", locataire.toString())
                .claim("amr", preuves));
    }

    /** Jeton d'un utilisateur dont les permissions ne valent que pour une installation (MT-07, CA-2). */
    public static String porteurLimite(UUID locataire, UUID installation, String... permissions) {
        return preparer(new Acces(locataire, true, List.of(permissions), Optional.of(installation)));
    }

    /** Jeton doté de ses permissions sans inscrire le tenant : pour vérifier le refus d'un tenant inconnu (MT-01, CA-4). */
    public static String porteurNonInscrit(UUID locataire, String... permissions) {
        return preparer(new Acces(locataire, false, List.of(permissions), Optional.empty()));
    }

    /**
     * Jeton du même utilisateur que {@link #porteur}, rattaché à cette organisation partenaire (prestataire ou fournisseur) au lieu
     * du donneur d'ordre : son historique d'appartenances est remplacé par une seule période en cours (ADR 0201).
     */
    public static String porteurRattache(UUID locataire, UUID partenaire, String... permissions) {
        String jeton = porteur(locataire, permissions);
        String sujet = sujet(permissions);
        var base = IntegrationPostgres.proprietaire();
        base.sql("DELETE FROM identite.appartenance_organisation WHERE locataire_id = :t::uuid AND utilisateur_id = md5(:t || :s)::uuid")
                .param("t", locataire.toString()).param("s", sujet).update();
        base.sql("INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, donneur_ordre, partenaire_id, debut) "
                        + "VALUES (:t::uuid, md5(:t || :s || 'appartenance')::uuid, md5(:t || :s)::uuid, false, :p, :debut)")
                .param("t", locataire.toString()).param("s", sujet).param("p", partenaire).param("debut", DEBUT_APPARTENANCE).update();
        return jeton;
    }

    /**
     * Rattache au donneur d'ordre un utilisateur créé hors de {@link #porteur} (SQL, SCIM, invitation, connexion locale) : sans
     * appartenance en vigueur, ses rôles n'ouvrent rien (ADR 0201, refus fermé).
     */
    public static void rattacherAuDonneurDOrdre(UUID locataire, UUID utilisateur) {
        IntegrationPostgres.proprietaire().sql("INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, "
                        + "donneur_ordre, debut) VALUES (:t, :id, :u, true, :debut)")
                .param("t", locataire).param("id", UUID.randomUUID()).param("u", utilisateur).param("debut", DEBUT_APPARTENANCE)
                .update();
    }

    /** Jeton bien signé d'un tenant inscrit, mais sans sujet : personne n'est authentifié (tests de pénétration). */
    public static String porteurSansSujet(UUID locataire, String... permissions) {
        inscrire(locataire);
        return "Bearer " + signer(new JWTClaimsSet.Builder().claim("locataire", locataire.toString()).claim("permissions", List.of(permissions)));
    }

    /** Jeton d'un sujet sans aucun rôle dans le tenant (inscrit) : ex. l'administrateur initial d'un tenant neuf. */
    public static String porteurSujet(UUID locataire, String sujet) {
        inscrire(locataire);
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject(sujet).claim("locataire", locataire.toString()));
    }

    /** Sujet porté par les jetons de ces permissions (pour vérifier l'acteur consigné, par exemple). */
    public static String sujet(String... permissions) {
        return sujet(List.of(permissions), Optional.empty());
    }

    /** Jeton d'un opérateur de la plateforme (ADR 0011) : portée « plateforme », sans tenant. */
    public static String porteurPlateforme(String... permissions) {
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject("operateur-test").claim("portee", "plateforme")
                .claim("permissions", List.of(permissions)));
    }

    /** Jeton d'un opérateur de la plateforme nommé : deux opérateurs distincts pour la double validation (MT-09 b). */
    public static String porteurPlateformeSujet(String sujet, String... permissions) {
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject(sujet).claim("portee", "plateforme")
                .claim("permissions", List.of(permissions)));
    }

    public static String porteurSansLocataire(String... permissions) {
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject("utilisateur-test")
                .claim("permissions", List.of(permissions)));
    }

    /** Inscrit le tenant au registre (hors RLS, connexion propriétaire), une seule fois. */
    public static void inscrire(UUID locataire) {
        try {
            inscrireMaintenant(locataire);
        } catch (DataAccessException registreAbsent) {
            EN_ATTENTE.add(new Acces(locataire, true, List.of(), Optional.empty()));
        }
    }

    /** Accès préparés avant les migrations (champs d'une classe de test) : appliqués avant chaque test. */
    static void inscrireEnAttente() {
        EN_ATTENTE.forEach(Jetons::appliquer);
        EN_ATTENTE.clear();
    }

    private static String preparer(Acces acces) {
        try {
            appliquer(acces);
        } catch (DataAccessException schemaAbsent) {
            EN_ATTENTE.add(acces);
        }
        return "Bearer " + signer(new JWTClaimsSet.Builder().subject(acces.sujet())
                .claim("locataire", acces.locataire().toString()).claim("permissions", acces.permissions()));
    }

    private static void appliquer(Acces acces) {
        if (acces.inscrireLeTenant()) {
            inscrireMaintenant(acces.locataire());
        }
        if (acces.permissions().isEmpty()) {
            return;
        }
        String sujet = acces.sujet();
        UUID locataire = acces.locataire();
        var base = IntegrationPostgres.proprietaire();
        base.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t::uuid, md5(:t || :s || 'role')::uuid, :code, "
                + "'Rôle de test') ON CONFLICT DO NOTHING").param("t", locataire.toString()).param("s", sujet)
                .param("code", "r-" + sujet.substring(5)).update();
        acces.permissions().stream().filter(permission -> !permission.startsWith(PREFIXE_PLATEFORME))
                .forEach(permission -> base.sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) "
                        + "VALUES (:t::uuid, md5(:t || :s || 'role')::uuid, :p) ON CONFLICT DO NOTHING")
                        .param("t", locataire.toString()).param("s", sujet).param("p", permission).update());
        base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t::uuid, "
                + "md5(:t || :s)::uuid, :s, 'Utilisateur de test', true) ON CONFLICT DO NOTHING")
                .param("t", locataire.toString()).param("s", sujet).update();
        base.sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id, installation_id) VALUES "
                        + "(:t::uuid, md5(:t || :s || 'attribution')::uuid, md5(:t || :s)::uuid, md5(:t || :s || 'role')::uuid, "
                        + ":installation) ON CONFLICT DO NOTHING")
                .param("t", locataire.toString()).param("s", sujet).param("installation", acces.installation().orElse(null))
                .update();
        base.sql("INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, donneur_ordre, debut) "
                        + "SELECT :t::uuid, md5(:t || :s || 'appartenance')::uuid, md5(:t || :s)::uuid, true, :debut WHERE NOT EXISTS ("
                        + "SELECT 1 FROM identite.appartenance_organisation WHERE locataire_id = :t::uuid AND utilisateur_id = md5(:t || :s)::uuid)")
                .param("t", locataire.toString()).param("s", sujet).param("debut", DEBUT_APPARTENANCE).update();
    }

    private static void inscrireMaintenant(UUID locataire) {
        IntegrationPostgres.proprietaire().sql("INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, "
                        + "fuseau_horaire, administrateur_initial) VALUES (:id, :code, 'Tenant de test', 'fr-CA,en-CA', "
                        + "'America/Toronto', 'administrateur-initial-test') ON CONFLICT DO NOTHING")
                .param("id", locataire).param("code", "t-" + locataire.toString().replace("-", "")).update();
    }

    private static String sujet(List<String> permissions, Optional<UUID> installation) {
        try {
            MessageDigest empreinte = MessageDigest.getInstance("SHA-256");
            String cle = permissions.stream().sorted().toList() + installation.map(UUID::toString).orElse("*");
            return "test-" + HexFormat.of().formatHex(empreinte.digest(cle.getBytes(StandardCharsets.UTF_8))).substring(0, 24);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String signer(JWTClaimsSet.Builder revendications) {
        Instant maintenant = Instant.now();
        JWTClaimsSet jeton = revendications.issueTime(Date.from(maintenant))
                .expirationTime(Date.from(maintenant.plus(Duration.ofMinutes(5)))).build();
        SignedJWT signe = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), jeton);
        try {
            signe.sign(new MACSigner(SECRET.getBytes(StandardCharsets.UTF_8)));
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
        return signe.serialize();
    }
}
