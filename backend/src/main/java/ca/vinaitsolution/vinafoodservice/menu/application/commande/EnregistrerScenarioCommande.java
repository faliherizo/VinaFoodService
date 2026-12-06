package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.List;
import java.util.Objects;

/** Enregistrer un scénario de simulation d'un cycle (VF-20, ADR 0151) : nom, période et variations saisies, par une personne. */
public record EnregistrerScenarioCommande(LocataireId locataire, CycleId cycle, Saisie saisie, Acteur auteur) {

    /** Nom, période et variations, tels que saisis. */
    public record Saisie(String nom, RecommanderRequete.Periode periode, List<SimulerRequete.Variation> variations) {

        public Saisie {
            Objects.requireNonNull(periode, "periode");
            variations = List.copyOf(variations);
        }
    }

    public EnregistrerScenarioCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
