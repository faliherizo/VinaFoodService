package ca.vinaitsolution.vinafoodservice.identite.infrastructure.mandataire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

/**
 * Compte local d'un tenant neuf dont la seule plage interne est {@value #PLAGE}, et sa connexion par un vrai client HTTP sur le
 * Tomcat de l'essai (VM-06b) : l'adresse source vient de la socket (boucle locale), ou de {@code X-Forwarded-For} si Tomcat croit
 * le mandataire. Le compte n'a pas de second facteur : hors plage interne, la connexion l'exige (403 enrôlement requis).
 */
final class CompteSurTomcat {

    static final String PLAGE = "10.0.0.0/8";
    static final String ADRESSE_INTERNE = "10.20.30.40";
    private static final String MOT_DE_PASSE = "Hopital-2026";

    private final UUID tenant = UUID.randomUUID();
    private final String sujet = "tomcat-" + UUID.randomUUID().toString().substring(0, 8);

    CompteSurTomcat(HachageMotDePasse hachage) {
        Jetons.inscrire(tenant);
        UUID utilisateur = UUID.randomUUID();
        UUID role = UUID.randomUUID();
        var base = IntegrationPostgres.POSTGRES;
        var jdbc = org.springframework.jdbc.core.simple.JdbcClient.create(new org.springframework.jdbc.datasource.DriverManagerDataSource(
                base.getJdbcUrl(), base.getUsername(), base.getPassword()));
        jdbc.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (?, ?, ?, 'Tomcat', true)")
                .params(tenant, utilisateur, sujet).update();
        jdbc.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (?, ?, ?, 'Lecture')")
                .params(tenant, role, "lect-" + role.toString().substring(0, 8)).update();
        jdbc.sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) VALUES (?, ?, 'identite.lire')")
                .params(tenant, role).update();
        jdbc.sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (?, ?, ?, ?)")
                .params(tenant, UUID.randomUUID(), utilisateur, role).update();
        jdbc.sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes, "
                + "validite_lien_minutes, longueur_minimale) VALUES (?, true, 5, 15, 15, 8)").params(tenant).update();
        jdbc.sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe) VALUES (?, ?, ?, ?)")
                .params(tenant, utilisateur, sujet + "@exemple.qc.ca", hachage.hacher(new MotDePasse(MOT_DE_PASSE)).valeur()).update();
        jdbc.sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (?, ?, CAST(? AS cidr), 'Établissement')")
                .params(tenant, UUID.randomUUID(), PLAGE).update();
    }

    /** Connexion locale par le vrai client HTTP, avec ou sans {@code X-Forwarded-For} ; rend le statut. */
    int connecter(int port, String adresseDeclaree) throws IOException, InterruptedException {
        String corps = "{\"organisation\": \"t-" + tenant.toString().replace("-", "") + "\", \"identifiant\": \"" + sujet
                + "\", \"motDePasse\": \"" + MOT_DE_PASSE + "\"}";
        HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/connexion/locale/sessions"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(corps));
        if (!adresseDeclaree.isEmpty()) {
            requete.header("X-Forwarded-For", adresseDeclaree);
        }
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(requete.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }
}
