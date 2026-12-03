package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Événements, rubriques et horloge d'exemple. */
public final class IncidentFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-11-12T22:00:00Z");

    private IncidentFabrique() {
    }

    public static Rubriques rubriques(String mesures) {
        return new Rubriques("Identifiants de 4 dossiers", "Démasquages répétés", new Rubriques.Periode(MAINTENANT.minusSeconds(3600), MAINTENANT),
                MAINTENANT, new Rubriques.Personnes(4, 4), mesures);
    }

    public static EvenementSecurite signale(LocataireId locataire, String acteur, Instant le) {
        return EvenementSecurite.signaler(new EvenementSecurite.Origine(new EvenementSecuriteId(UUID.randomUUID()), locataire,
                NatureEvenement.ACCES_ANORMAL, acteur, le), rubriques("Signalement immédiat"));
    }

    public static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.of(2026, 11, 12);
            }
        };
    }
}
