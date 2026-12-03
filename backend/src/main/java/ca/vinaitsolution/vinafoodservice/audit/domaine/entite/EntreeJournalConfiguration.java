package ca.vinaitsolution.vinafoodservice.audit.domaine.entite;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Entrée immuable du journal de configuration (MT-05, règles 2 et 3) : maillon de la chaîne du tenant, dont l'empreinte couvre
 * l'empreinte précédente et tous les champs de l'entrée.
 */
public record EntreeJournalConfiguration(LocataireId locataire, long rang, Instant horodatage, Modification modification, int version,
                                         Chainage chainage) {

    /** Empreinte précédente et empreinte de l'entrée (SHA-256 hexadécimal). */
    public record Chainage(String precedente, String empreinte) {

        public Chainage {
            Objects.requireNonNull(precedente, "precedente");
            Objects.requireNonNull(empreinte, "empreinte");
        }
    }

    /**
     * L'horodatage est ramené à la microseconde, précision de {@code TIMESTAMPTZ} : l'empreinte calculée à l'écriture est ainsi
     * identique à celle recalculée sur l'entrée relue.
     */
    public EntreeJournalConfiguration {
        Objects.requireNonNull(locataire, "locataire");
        horodatage = Objects.requireNonNull(horodatage, "horodatage").truncatedTo(ChronoUnit.MICROS);
        Objects.requireNonNull(modification, "modification");
        Objects.requireNonNull(chainage, "chainage");
        if (rang < 1 || version < 1) {
            throw new IllegalArgumentException("rang et version commencent à 1");
        }
    }

    /** Maillon suivant la tête : rang + 1, empreinte calculée par la fonction d'empreinte injectée. */
    public static EntreeJournalConfiguration suivante(LocataireId locataire, TeteChaine tete, Contexte contexte, UnaryOperator<String> empreinte) {
        long rang = tete.rang() + 1;
        Contexte juste = new Contexte(contexte.horodatage().truncatedTo(ChronoUnit.MICROS), contexte.modification(), contexte.version());
        String texte = texte(tete.empreinte(), rang, juste);
        return new EntreeJournalConfiguration(locataire, rang, juste.horodatage(), juste.modification(), juste.version(),
                new Chainage(tete.empreinte(), empreinte.apply(texte)));
    }

    /** Ce qui est daté et versionné : horodatage, modification et version de l'objet. */
    public record Contexte(Instant horodatage, Modification modification, int version) {
    }

    /** L'empreinte recalculée correspond-elle à l'empreinte enregistrée ? */
    public boolean estIntegre(UnaryOperator<String> empreinte) {
        return chainage.empreinte().equals(empreinte.apply(texte(chainage.precedente(), rang,
                new Contexte(horodatage, modification, version))));
    }

    /** Texte canonique empreinté : un champ par ligne, contenu trié par chemin. */
    static String texte(String precedente, long rang, Contexte contexte) {
        Modification modification = contexte.modification();
        String contenu = modification.contenu().entrySet().stream().map(entree -> entree.getKey() + "=" + entree.getValue())
                .collect(Collectors.joining("\n"));
        return String.join("\n", precedente, Long.toString(rang), contexte.horodatage().toString(), modification.acteur(),
                modification.domaine().code(), modification.objet(), Integer.toString(contexte.version()), contenu);
    }
}
