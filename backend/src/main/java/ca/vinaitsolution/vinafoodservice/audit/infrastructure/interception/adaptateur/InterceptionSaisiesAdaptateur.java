package ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.TracerSaisieCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.TracerSaisieGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.SortedMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Journal des saisies par interception (EF-62, ADR 0156) : la saisie annotée et l'écriture de sa trace s'exécutent dans une même
 * transaction ; l'échec de l'une ou de l'autre annule tout — une saisie n'existe jamais sans sa trace. Le contenu tracé est la
 * commande aplatie, sans tenant ni auteur, ni texte libre (motif, commentaire) : seules les valeurs saisies sont gardées.
 */
@Aspect
@Component
public class InterceptionSaisiesAdaptateur {

    static final String SEPARATEUR = "|";
    static final String ABSENT = "-";

    private final TransactionTemplate transaction;
    private final ObjectProvider<TracerSaisieGestionnaire> journal;
    private final ContexteUtilisateur utilisateur;
    private final Outils outils;

    /** Lecture de la commande, identifiants et temps. */
    public record Outils(JsonMapper json, GenerateurIdentifiant identifiants, Horloge horloge) {
    }

    public InterceptionSaisiesAdaptateur(TransactionTemplate transaction, ObjectProvider<TracerSaisieGestionnaire> journal,
                                         ContexteUtilisateur utilisateur, Outils outils) {
        this.transaction = transaction;
        this.journal = journal;
        this.utilisateur = utilisateur;
        this.outils = outils;
    }

    @Around("@annotation(tracee)")
    public Object tracer(ProceedingJoinPoint point, SaisieTracee tracee) {
        return transaction.execute(etat -> {
            Object resultat = InterceptionConfigurationAdaptateur.poursuivre(point);
            JsonNode commande = outils.json().valueToTree(point.getArgs()[0]);
            LocataireId locataire = new LocataireId(UUID.fromString(commande.path("locataire").path("valeur").asString()));
            journal.getObject().traiter(new TracerSaisieCommande(locataire, trace(tracee, commande)));
            return resultat;
        });
    }

    private TraceSaisie trace(SaisieTracee tracee, JsonNode commande) {
        String objet = Arrays.stream(tracee.objet()).map(chemin -> texte(commande, chemin).orElse(ABSENT))
                .collect(Collectors.joining(SEPARATEUR));
        TraceSaisie.Repere repere = new TraceSaisie.Repere(objet, texte(commande, tracee.site()).flatMap(InterceptionSaisiesAdaptateur::uuid),
                texte(commande, tracee.jour()).flatMap(InterceptionSaisiesAdaptateur::jour));
        return new TraceSaisie(outils.identifiants().nouveau(), tracee.nature(), repere,
                texte(commande, tracee.valeur()).flatMap(InterceptionSaisiesAdaptateur::nombre), contenu(commande),
                new TraceSaisie.Signature(auteur(commande), outils.horloge().maintenant()));
    }

    /** Commande aplatie comme au journal de configuration, sans les textes libres. */
    static SortedMap<String, String> contenu(JsonNode commande) {
        SortedMap<String, String> contenu = InterceptionConfigurationAdaptateur.contenu(commande);
        contenu.keySet().removeIf(chemin -> chemin.toLowerCase(Locale.ROOT).contains("motif")
                || chemin.toLowerCase(Locale.ROOT).contains("commentaire"));
        return contenu;
    }

    private Acteur auteur(JsonNode commande) {
        JsonNode sujet = commande.path("auteur").path("sujet");
        return sujet.isString() ? new Acteur(sujet.asString()) : utilisateur.acteur();
    }

    /** Valeur simple au chemin pointé (« saisie.siteId ») ; un objet valeur rend son champ « valeur ». */
    static Optional<String> texte(JsonNode commande, String chemin) {
        if (chemin.isEmpty()) {
            return Optional.empty();
        }
        JsonNode noeud = commande;
        for (String segment : chemin.split("\\.")) {
            noeud = noeud.path(segment);
        }
        if (noeud.isObject() && noeud.has("valeur")) {
            noeud = noeud.get("valeur");
        }
        return noeud.isValueNode() && !noeud.isNull() ? Optional.of(noeud.asString()) : Optional.empty();
    }

    private static Optional<UUID> uuid(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }

    private static Optional<LocalDate> jour(String texte) {
        try {
            return Optional.of(LocalDate.parse(texte));
        } catch (DateTimeParseException malForme) {
            return Optional.empty();
        }
    }

    private static Optional<BigDecimal> nombre(String texte) {
        try {
            return Optional.of(new BigDecimal(texte));
        } catch (NumberFormatException malForme) {
            return Optional.empty();
        }
    }
}
