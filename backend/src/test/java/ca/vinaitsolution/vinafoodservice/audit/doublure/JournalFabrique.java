package ca.vinaitsolution.vinafoodservice.audit.doublure;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

/** Données de test du journal de configuration (MT-05) ; empreinte de test déterministe, distincte de SHA-256. */
public final class JournalFabrique {

    public static final Instant LE = Instant.parse("2026-11-12T13:00:00Z");
    public static final UnaryOperator<String> EMPREINTE = texte -> String.format("%08x", texte.hashCode()) + texte.length();

    private JournalFabrique() {
    }

    public static Modification modification(String domaine, String objet, Map<String, String> contenu) {
        return new Modification("admin-1", new DomaineConfiguration(domaine), objet, new TreeMap<>(contenu));
    }

    public static EntreeJournalConfiguration entree(LocataireId locataire, TeteChaine tete, Modification modification, int version) {
        return EntreeJournalConfiguration.suivante(locataire, tete, new EntreeJournalConfiguration.Contexte(LE.plusSeconds(tete.rang()),
                modification, version), EMPREINTE);
    }

    /** Tête qui suit l'entrée donnée. */
    public static TeteChaine apres(EntreeJournalConfiguration entree) {
        return new TeteChaine(entree.rang(), entree.chainage().empreinte());
    }
}
