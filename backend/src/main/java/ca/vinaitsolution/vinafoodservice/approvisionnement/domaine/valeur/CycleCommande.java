package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce qui suit l'envoi d'une commande (VF-92 ; ADR 0206) : numéro du dernier avenant (0 : bon d'origine), confirmation de la version
 * courante, annulation, échecs d'envoi par canal.
 */
public record CycleCommande(int avenant, Optional<Confirmation> confirmation, Optional<Annulation> annulation, EchecsEnvoi echecs) {

    public static final CycleCommande INITIAL = new CycleCommande(0, Optional.empty(), Optional.empty(), EchecsEnvoi.AUCUN);

    public CycleCommande {
        Objects.requireNonNull(confirmation, "confirmation");
        Objects.requireNonNull(annulation, "annulation");
        Objects.requireNonNull(echecs, "echecs");
        if (avenant < 0 || avenant > Avenant.NUMERO_MAX) {
            throw new IllegalArgumentException("Numéro d'avenant de 0 à " + Avenant.NUMERO_MAX);
        }
    }

    public CycleCommande confirme(Confirmation par) {
        return new CycleCommande(avenant, Optional.of(par), annulation, EchecsEnvoi.AUCUN);
    }

    public CycleCommande annule(Annulation par) {
        return new CycleCommande(avenant, confirmation, Optional.of(par), EchecsEnvoi.AUCUN);
    }

    /** Nouvel avenant : la confirmation et les échecs de la version précédente ne valent plus. */
    public CycleCommande amende(int numero) {
        return new CycleCommande(numero, Optional.empty(), annulation, EchecsEnvoi.AUCUN);
    }

    public CycleCommande avec(EchecsEnvoi nouveaux) {
        return new CycleCommande(avenant, confirmation, annulation, nouveaux);
    }
}
