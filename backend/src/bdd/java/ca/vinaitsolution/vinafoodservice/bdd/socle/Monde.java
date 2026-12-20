package ca.vinaitsolution.vinafoodservice.bdd.socle;

import io.cucumber.spring.ScenarioScope;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * État d'un scénario (une instance par scénario) : un tenant neuf (les scénarios ne partagent aucune donnée), les identifiants créés
 * nommés par le scénario, le profil courant et la dernière réponse de l'API.
 */
@ScenarioScope
public class Monde {

    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");
    private static final Pattern JOUR_RELATIF = Pattern.compile("\\$\\{aujourdhui([+-]\\d+)?}");
    private final UUID locataire = UUID.randomUUID();
    private final Map<String, String> identifiants = new HashMap<>();
    private Reponse derniere;
    private Map<String, String> entetes = Map.of();

    public UUID locataire() {
        return locataire;
    }

    public void retenir(String nom, String valeur) {
        identifiants.put(nom, valeur);
    }

    public String identifiant(String nom) {
        return Optional.ofNullable(identifiants.get(nom))
                .orElseThrow(() -> new IllegalStateException("Aucun identifiant « " + nom + " » retenu par ce scénario"));
    }

    /**
     * Remplace chaque {@code ${nom}} par l'identifiant retenu, {@code ${locataire}} par le tenant et {@code ${aujourdhui}},
     * {@code ${aujourdhui+5}}, {@code ${aujourdhui-3}} par le jour civil de la plateforme décalé (les dates d'effet admises dépendent
     * du jour d'exécution) ; {@code ${semaine}} par la semaine ISO de ce jour ({@code AAAA-Www}, contrôle des prix VF-21) ;
     * {@code ${annee}} par l'année UTC du jour, exercice des écritures datées du jour UTC (VF-48).
     */
    public String remplir(String gabarit) {
        String rempli = jours(gabarit.replace("${locataire}", locataire.toString()).replace("${semaine}", semaine())
                .replace("${annee}", String.valueOf(LocalDate.now(ZoneOffset.UTC).getYear())));
        for (Map.Entry<String, String> entree : identifiants.entrySet()) {
            rempli = rempli.replace("${" + entree.getKey() + "}", entree.getValue());
        }
        if (rempli.contains("${")) {
            throw new IllegalStateException("Gabarit incomplet : " + rempli.substring(rempli.indexOf("${")));
        }
        return rempli;
    }

    private static String semaine() {
        LocalDate jour = LocalDate.now(FUSEAU);
        return String.format("%d-W%02d", jour.get(IsoFields.WEEK_BASED_YEAR), jour.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    private static String jours(String gabarit) {
        Matcher jour = JOUR_RELATIF.matcher(gabarit);
        StringBuilder rempli = new StringBuilder();
        while (jour.find()) {
            long decalage = jour.group(1) == null ? 0 : Long.parseLong(jour.group(1));
            jour.appendReplacement(rempli, LocalDate.now(FUSEAU).plusDays(decalage).toString());
        }
        return jour.appendTail(rempli).toString();
    }

    public void repondu(Reponse reponse) {
        derniere = reponse;
    }

    /** En-têtes de la dernière réponse (ETag, Location, Retry-After…), noms en minuscules. */
    public void entetes(Map<String, String> recus) {
        entetes = Map.copyOf(recus);
    }

    public Optional<String> entete(String nom) {
        return Optional.ofNullable(entetes.get(nom.toLowerCase(java.util.Locale.ROOT)));
    }

    public Reponse derniere() {
        return Optional.ofNullable(derniere).orElseThrow(() -> new IllegalStateException("Aucune requête envoyée par ce scénario"));
    }

    /** Réponse de l'API : statut, corps (texte), type de contenu et nom du fichier joint (export). */
    public record Reponse(int statut, String corps, String typeContenu, String disposition) {
    }
}
