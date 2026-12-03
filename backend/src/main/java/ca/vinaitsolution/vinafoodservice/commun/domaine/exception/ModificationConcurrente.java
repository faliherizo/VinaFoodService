package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * La modification a été préparée sur une version dépassée (EF-03, ADR 0040) : 409 nommant l'auteur et l'instant de la version
 * courante. Types neutres (sujet, instant) : les exceptions ne dépendent pas des objets valeur. Le message ne porte ni l'auteur
 * ni le contenu.
 */
public class ModificationConcurrente extends ConflitMetier {

    public static final String CODE = "commun.conflit.modification-concurrente";

    private final transient Optional<String> sujetAuteur;
    private final Instant modifieLe;

    /**
     * @param sujetAuteur sujet de l'auteur de la version courante ; vide pour une version antérieure au suivi des versions
     * @param modifieLe   instant de la version courante
     */
    public ModificationConcurrente(Optional<String> sujetAuteur, Instant modifieLe) {
        super(CODE);
        this.sujetAuteur = Objects.requireNonNull(sujetAuteur, "sujetAuteur");
        this.modifieLe = Objects.requireNonNull(modifieLe, "modifieLe");
    }

    public Optional<String> sujetAuteur() {
        return sujetAuteur;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
