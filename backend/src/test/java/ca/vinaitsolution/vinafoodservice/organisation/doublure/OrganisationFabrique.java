package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;

import java.time.LocalDate;
import java.util.UUID;

/** Données de test du module organisation. */
public final class OrganisationFabrique {

    public static final LocalDate OUVERTURE = LocalDate.parse("2020-01-01");

    private OrganisationFabrique() {
    }

    public static Installation installation(LocataireId locataire, String code) {
        return new Installation(new InstallationId(UUID.randomUUID()), locataire,
                new Description(new CodeStructure(code), new NomStructure("Hôpital " + code)),
                PeriodeActivite.ouverteLe(OUVERTURE));
    }

    public static Description description(String code) {
        return new Description(new CodeStructure(code), new NomStructure("Unité " + code));
    }
}
