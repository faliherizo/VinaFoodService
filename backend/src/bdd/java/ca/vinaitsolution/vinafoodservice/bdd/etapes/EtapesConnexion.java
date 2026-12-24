package ca.vinaitsolution.vinafoodservice.bdd.etapes;

import ca.vinaitsolution.vinafoodservice.bdd.socle.Api;
import ca.vinaitsolution.vinafoodservice.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinafoodservice.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinafoodservice.bdd.socle.Monde;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AuthentificationAnnuaireFactice;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur.CalculTotpAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.After;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Connexion locale, politique de mot de passe et réinitialisation (VM-02, VM-02b : EF-30, EF-32) ; annuaire, rôles par
 * groupe (EF-31) et second facteur hors réseau (VM-06 : EF-30, EF-31, EF-33). Jeu : {@code connexion.json}. Les comptes et les rôles sont
 * posés en base (l'inscription d'un utilisateur vient de l'annuaire de l'organisme) ; tout le reste passe par l'API publique ou
 * d'administration. MockMvc présente l'adresse 127.0.0.1, interne tant que la plage du jeu est déclarée.
 */
public class EtapesConnexion {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("connexion");
    private static final String LOCALE = "/api/v1/connexion/locale";
    private static final String ANNUAIRE = "/api/v1/connexion/annuaire/sessions";
    private static final String SECOND_FACTEUR = "/api/v1/connexion/second-facteur";
    private static final String ROLES = "/api/v1/acces/roles";
    private final Monde monde;
    private final Api api;
    private final AuthentificationAnnuaireFactice annuaire;
    private final String sujet = "bdd-" + UUID.randomUUID().toString().substring(0, 8);
    private final UUID utilisateur = UUID.randomUUID();
    private String session = "";
    private String lienEmploye = "";
    private String defi = "";
    private List<String> codesSecours = List.of();

    public EtapesConnexion(Monde monde, Api api, AuthentificationAnnuaireFactice annuaire) {
        this.monde = monde;
        this.api = api;
        this.annuaire = annuaire;
    }

    @After
    public void retablirLAnnuaire() {
        annuaire.retablir();
    }

    private String administrateur() {
        return Jetons.porteur(monde.locataire(), "identite.lire", "identite.administrer");
    }

    private String organisation() {
        return "t-" + monde.locataire().toString().replace("-", "");
    }

    private Monde.Reponse appeler(String jeton, String methode, String chemin, ObjectNode corps) {
        return api.executer(jeton, new Api.Requete(methode, chemin, corps == null ? "" : corps.toString(), Map.of()));
    }

    private static ObjectNode corps() {
        return JsonNodeFactory.instance.objectNode();
    }

    private Monde.Reponse attendu(int statut, Monde.Reponse reponse) {
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(statut);
        return reponse;
    }

    /**
     * Utilisateur actif du tenant, rattaché au donneur d'ordre (ADR 0201), muni d'un rôle « identite.lire » (une session ne porte
     * aucune permission : résolues au serveur).
     */
    private UUID roleDeLecture() {
        UUID role = UUID.randomUUID();
        var base = ContexteBdd.base();
        base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :id, :s, 'BDD', true)")
                .param("t", monde.locataire()).param("id", utilisateur).param("s", sujet).update();
        base.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t, :r, :c, 'Lecture des accès')")
                .param("t", monde.locataire()).param("r", role).param("c", "lect-" + role.toString().substring(0, 8)).update();
        base.sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) VALUES (:t, :r, 'identite.lire')")
                .param("t", monde.locataire()).param("r", role).update();
        attendu(204, appeler(administrateur(), "PUT", "/api/v1/acces/utilisateurs/" + utilisateur + "/organisation",
                corps().put("donneurOrdre", true)));
        return role;
    }

    private void plageInterne() {
        attendu(201, appeler(administrateur(), "POST", "/api/v1/acces/reseaux-internes", (ObjectNode) JEU.noeud("/plageInterne")));
    }

    @Étantdonné("une personne au compte local, depuis le réseau de l'organisme")
    public void unComptelocal() {
        UUID role = roleDeLecture();
        ContexteBdd.base().sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (:t, :a, :u, :r)")
                .param("t", monde.locataire()).param("a", UUID.randomUUID()).param("u", utilisateur).param("r", role).update();
        attendu(204, appeler(administrateur(), "POST", "/api/v1/acces/connexion-locale", (ObjectNode) JEU.noeud("/parametresLocaux")));
        plageInterne();
        attendu(202, appeler(administrateur(), "POST", "/api/v1/acces/utilisateurs/" + utilisateur + "/compte-local",
                corps().put("courriel", sujet + JEU.texte("/courriel"))));
    }

    /** Lien posé en base (le courriel n'est pas lu) : seule son empreinte est conservée, comme à l'émission réelle. */
    private String lien(Instant expireLe) {
        String jeton = (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "").substring(0, 43);
        ContexteBdd.base().sql("DELETE FROM identite.lien_reinitialisation WHERE locataire_id = :t AND utilisateur_id = :u")
                .param("t", monde.locataire()).param("u", utilisateur).update();
        ContexteBdd.base().sql("INSERT INTO identite.lien_reinitialisation (locataire_id, empreinte, utilisateur_id, emis_le, expire_le) "
                        + "VALUES (:t, :e, :u, :emis, :expire)").param("t", monde.locataire()).param("e", empreinte(jeton))
                .param("u", utilisateur).param("emis", Timestamp.from(expireLe.minus(Duration.ofMinutes(30))))
                .param("expire", Timestamp.from(expireLe)).update();
        return jeton;
    }

    private static String empreinte(String jeton) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException(absent);
        }
    }

    private Monde.Reponse definir(String jeton, String motDePasse) {
        lienEmploye = jeton;
        return appeler("", "POST", LOCALE + "/mot-de-passe", corps().put("organisation", organisation()).put("jeton", jeton)
                .put("motDePasse", JEU.texte("/motsDePasse/" + motDePasse)));
    }

    @Et("son mot de passe défini par le lien reçu")
    public void sonMotDePasseDefini() {
        attendu(204, definir(lien(Instant.now().plus(Duration.ofMinutes(15))), "bon"));
    }

    /** Sujet du compte local, tiré au hasard par scénario : retenu pour le comparer à l'acteur en cause d'un événement (VF-76). */
    @Et("son identifiant est retenu sous {texte}")
    public void sonIdentifiantEstRetenu(String nom) {
        monde.retenir(nom, sujet);
    }

    @Et("{int} échecs de connexion déjà consignés pour son compte")
    public void desEchecsConsignes(int echecs) {
        ContexteBdd.base().sql("UPDATE identite.compte_local SET echecs_consecutifs = :e WHERE locataire_id = :t AND utilisateur_id = :u")
                .param("e", echecs).param("t", monde.locataire()).param("u", utilisateur).update();
    }

    private Monde.Reponse connecterLocalement(String organisation, String identifiant, String motDePasse) {
        return appeler("", "POST", LOCALE + "/sessions", corps().put("organisation", organisation).put("identifiant", identifiant)
                .put("motDePasse", JEU.texte("/motsDePasse/" + motDePasse)));
    }

    @Et("elle a ouvert une session locale")
    public void elleAOuvertUneSession() {
        session = "Bearer " + JsonPath.read(attendu(201, connecterLocalement(organisation(), sujet, "bon")).corps(), "$.jeton");
    }

    @Et("la connexion locale désactivée par l'administrateur des accès")
    public void laConnexionLocaleDesactivee() {
        attendu(204, appeler(administrateur(), "POST", "/api/v1/acces/connexion-locale",
                ((ObjectNode) JEU.noeud("/parametresLocaux")).deepCopy().put("estActive", false)));
    }

    @Quand("elle ouvre une session locale avec {texte}")
    public void elleOuvreUneSessionLocale(String cas) {
        Monde.Reponse reponse = switch (cas) {
            case "son mot de passe" -> connecterLocalement(organisation(), sujet, "bon");
            case "un mauvais mot de passe" -> connecterLocalement(organisation(), sujet, "mauvais");
            case "un identifiant inconnu" -> connecterLocalement(organisation(), "inconnu-" + sujet, "bon");
            case "une organisation inconnue" -> connecterLocalement("inconnue", sujet, "bon");
            default -> throw new IllegalArgumentException("Cas de connexion inconnu : " + cas);
        };
        if (reponse.statut() == 201) {
            session = "Bearer " + JsonPath.read(reponse.corps(), "$.jeton");
        }
    }

    @Quand("sa session consulte les rôles de l'organisme")
    public void saSessionConsulteLesRoles() {
        appeler(session, "GET", ROLES, null);
    }

    @Quand("sa session crée un rôle")
    public void saSessionCreeUnRole() {
        appeler(session, "POST", ROLES, corps());
    }

    @Quand("elle se déconnecte")
    public void elleSeDeconnecte() {
        attendu(204, appeler(session, "POST", LOCALE + "/deconnexion", corps()));
    }

    @Quand("elle définit le mot de passe {texte} par un lien valide")
    public void elleDefinitUnMotDePasse(String motDePasse) {
        definir(lien(Instant.now().plus(Duration.ofMinutes(15))), motDePasse);
    }

    @Quand("elle emploie à nouveau le lien déjà utilisé")
    public void elleReemploieLeLien() {
        definir(lienEmploye, "nouveau");
    }

    @Quand("elle emploie un lien expiré")
    public void elleEmploieUnLienExpire() {
        definir(lien(Instant.now().minus(Duration.ofMinutes(1))), "nouveau");
    }

    @Quand("un lien de réinitialisation est demandé pour {texte}")
    public void unLienEstDemande(String cas) {
        ContexteBdd.base().sql("DELETE FROM identite.lien_reinitialisation WHERE locataire_id = :t").param("t", monde.locataire()).update();
        String identifiant = "son compte".equals(cas) ? sujet : "inconnu-" + sujet;
        appeler("", "POST", LOCALE + "/reinitialisations", corps().put("organisation", organisation()).put("identifiant", identifiant));
    }

    @Quand("la politique de mot de passe de l'organisation est demandée au-delà du quota par minute")
    public void auDelaDuQuota() {
        for (int rang = 0; rang < JEU.noeud("/quotaOrganisationParMinute").asInt(); rang++) {
            attendu(200, appeler("", "GET", LOCALE + "/politique?organisation=" + organisation(), null));
        }
        appeler("", "GET", LOCALE + "/politique?organisation=" + organisation(), null);
    }

    @Alors("chaque règle non respectée est nommée sur le champ {texte}")
    public void chaqueRegleEstNommee(String champ) {
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$.erreurs[*].champ")).containsOnly(champ);
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$.erreurs[*].code"))
                .containsExactlyElementsOf(JEU.noeud("/reglesFaible").valueStream().map(regle -> regle.asString()).toList());
    }

    @Alors("{int} lien de réinitialisation est émis pour l'organisme")
    public void desLiensEmis(int nombre) {
        assertThat(ContexteBdd.base().sql("SELECT count(*) FROM identite.lien_reinitialisation WHERE locataire_id = :t")
                .param("t", monde.locataire()).query(Long.class).single()).isEqualTo(nombre);
    }

    @Étantdonné("une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture")
    public void unePersonneDeLAnnuaire() {
        UUID role = roleDeLecture();
        annuaire.inscrire(sujet, JEU.texte("/annuaire/motDePasse"), JEU.texte("/annuaire/groupe"));
        attendu(204, configurerLAnnuaire(JEU.texte("/annuaire/url"), "\"0\""));
        attendu(201, appeler(administrateur(), "POST", "/api/v1/acces/annuaire/groupes", corps().put("groupe", JEU.texte("/annuaire/groupe"))
                .put("roleId", role.toString())));
        plageInterne();
    }

    private Monde.Reponse configurerLAnnuaire(String url, String version) {
        ObjectNode configuration = corps().put("estActif", true).put("url", url).put("baseRecherche", AnnuaireFabrique.BASE)
                .put("attributIdentifiant", JEU.texte("/annuaire/attributIdentifiant")).put("baseGroupes", AnnuaireFabrique.GROUPES)
                .put("compteService", AnnuaireFabrique.SERVICE).put("certificatAutorite", AnnuaireFabrique.AUTORITE.certificatPem());
        return api.executer(administrateur(), new Api.Requete("PUT", "/api/v1/acces/annuaire", configuration.toString(),
                Map.of("If-Match", version)));
    }

    @Quand("l'administrateur des accès désigne un annuaire à l'adresse non chiffrée")
    public void unAnnuaireEnClair() {
        configurerLAnnuaire(JEU.texte("/annuaire/urlEnClair"), "\"0\"");
    }

    @Quand("les modes de connexion de {texte} sont demandés")
    public void lesModesSontDemandes(String cas) {
        appeler("", "GET", "/api/v1/connexion/modes?organisation=" + ("son organisme".equals(cas) ? organisation() : "inconnue"), null);
    }

    private Monde.Reponse connecterParLAnnuaire(String motDePasse) {
        return appeler("", "POST", ANNUAIRE, corps().put("organisation", organisation()).put("identifiant", sujet)
                .put("motDePasse", motDePasse));
    }

    @Quand("elle ouvre une session par l'annuaire avec {texte}")
    public void elleOuvreUneSessionParLAnnuaire(String cas) {
        Monde.Reponse reponse = connecterParLAnnuaire("son mot de passe".equals(cas) ? JEU.texte("/annuaire/motDePasse")
                : JEU.texte("/motsDePasse/mauvais"));
        if (reponse.statut() == 201) {
            session = "Bearer " + JsonPath.read(reponse.corps(), "$.jeton");
        }
        if (reponse.statut() == 202) {
            defi = JsonPath.read(reponse.corps(), "$.defi");
        }
    }

    @Et("l'annuaire de l'organisme est injoignable")
    public void lAnnuaireEstInjoignable() {
        annuaire.tomberEnPanne();
    }

    @Et("le groupe lui est retiré dans l'Active Directory")
    public void leGroupeEstRetire() {
        annuaire.changerGroupes(sujet);
    }

    @Et("l'organisme ne déclare aucune plage interne")
    public void aucunePlageInterne() {
        ContexteBdd.base().sql("DELETE FROM identite.plage_reseau_interne WHERE locataire_id = :t").param("t", monde.locataire()).update();
    }

    @Et("elle a enrôlé son second facteur depuis le réseau de l'organisme")
    public void elleAEnroleSonSecondFacteur() {
        elleOuvreUneSessionParLAnnuaire("son mot de passe");
        String ressaisi = JEU.texte("/annuaire/motDePasse");
        String cle = JsonPath.read(attendu(201, appeler(session, "POST", SECOND_FACTEUR + "/enrolement",
                corps().put("motDePasse", ressaisi))).corps(), "$.cle");
        String code = new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1).code(new SecretTotp(Base32.decoder(cle.replace(" ", ""))),
                SecondFacteur.pas(Instant.now()));
        codesSecours = JsonPath.read(attendu(200, appeler(session, "POST", SECOND_FACTEUR + "/enrolement/confirmation",
                corps().put("code", code).put("motDePasse", ressaisi))).corps(), "$.codesSecours");
    }

    @Quand("elle ressaisit un mauvais mot de passe {int} fois pour enrôler son second facteur")
    public void desRessaisiesFausses(int fois) {
        for (int rang = 0; rang < fois; rang++) {
            appeler(session, "POST", SECOND_FACTEUR + "/enrolement", corps().put("motDePasse", JEU.texte("/motsDePasse/mauvais")));
        }
    }

    @Quand("elle répond au défi avec {texte}")
    public void elleRepondAuDefi(String cas) {
        String code = "un code de secours".equals(cas) ? codesSecours.getFirst() : JEU.texte("/codeSecondFacteurFaux");
        Monde.Reponse reponse = appeler("", "POST", SECOND_FACTEUR, corps().put("organisation", organisation()).put("defi", defi)
                .put("code", code));
        if (reponse.statut() == 201) {
            session = "Bearer " + JsonPath.read(reponse.corps(), "$.jeton");
        }
    }

    @Alors("un second facteur lui est demandé")
    public void unSecondFacteurEstDemande() {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(202);
        assertThat(defi).isNotBlank();
    }

    /** Décodage Base32 (RFC 4648) de la clé lisible rendue à l'enrôlement. */
    private static final class Base32 {

        private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

        private static byte[] decoder(String texte) {
            byte[] octets = new byte[texte.length() * 5 / 8];
            int tampon = 0;
            int bits = 0;
            int rang = 0;
            for (char caractere : texte.toCharArray()) {
                tampon = (tampon << 5) | ALPHABET.indexOf(caractere);
                bits += 5;
                if (bits >= 8) {
                    octets[rang++] = (byte) (tampon >> (bits - 8));
                    bits -= 8;
                }
            }
            return octets;
        }
    }
}
