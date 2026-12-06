package ca.vinaitsolution.vinafoodservice.production.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Horloge, identifiants et publication des événements, injectés dans les écritures de la production. */
public record EnvironnementProduction(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur) {

    public EnvironnementProduction {
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(generateur, "generateur");
        Objects.requireNonNull(publicateur, "publicateur");
    }

    /** L'écriture de l'auteur, maintenant. */
    public Saisie saisie(Acteur auteur) {
        return new Saisie(auteur, horloge.maintenant());
    }

    /** Code d'erreur du jour saisi : requis s'il manque, hors bornes s'il sort de [aujourd'hui − arrière ; aujourd'hui + avant]. */
    public Optional<String> erreurJour(Optional<LocalDate> jour, int joursEnArriere, int joursEnAvant, String prefixe) {
        if (jour.isEmpty()) {
            return Optional.of(prefixe + ".jour-requis");
        }
        LocalDate aujourdhui = horloge.aujourdhui();
        boolean horsBornes = jour.get().isBefore(aujourdhui.minusDays(joursEnArriere)) || jour.get().isAfter(aujourdhui.plusDays(joursEnAvant));
        return horsBornes ? Optional.of(prefixe + ".jour-hors-bornes") : Optional.empty();
    }
}
