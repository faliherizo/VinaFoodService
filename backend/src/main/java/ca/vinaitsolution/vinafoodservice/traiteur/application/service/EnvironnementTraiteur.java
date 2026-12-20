package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.UniteDeTravail;

import java.util.List;
import java.util.Objects;

/** Horloge, identifiants, publication des événements et unité de travail, injectés dans les écritures du service de traiteur. */
public record EnvironnementTraiteur(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur,
                                    UniteDeTravail unite) {

    public EnvironnementTraiteur {
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(generateur, "generateur");
        Objects.requireNonNull(publicateur, "publicateur");
        Objects.requireNonNull(unite, "unite");
    }

    /**
     * Écrit, puis publie les événements dans la même unité de travail : leurs abonnés écrivent avec la demande, ou rien n'est écrit
     * (ADR 0171).
     */
    public void ecrireEtPublier(Runnable ecriture, List<? extends EvenementDomaine> evenements) {
        unite.executer(() -> {
            ecriture.run();
            evenements.forEach(publicateur::publier);
        });
    }
}
