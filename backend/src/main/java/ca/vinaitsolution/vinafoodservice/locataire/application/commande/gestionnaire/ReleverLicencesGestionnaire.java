package ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.ReleverLicencesCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Decompte;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.JourReleve;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;

/**
 * Relevé quotidien des licences d'un tenant (ENF-16, ADR 0114) : le jour du relevé est la date du tenant, dans son fuseau, à
 * l'instant de l'horloge ; les utilisateurs actifs se comptent à cet instant, les sites actifs ce jour-là. Rend {@code false} si le
 * jour était déjà relevé (le premier relevé reste intact).
 */
public class ReleverLicencesGestionnaire {

    private final LocataireLecture registre;
    private final Mesures mesures;
    private final ReleveLicencesRepository releves;
    private final Horloge horloge;

    public ReleverLicencesGestionnaire(LocataireLecture registre, Mesures mesures, ReleveLicencesRepository releves, Horloge horloge) {
        this.registre = registre;
        this.mesures = mesures;
        this.releves = releves;
        this.horloge = horloge;
    }

    public boolean traiter(ReleverLicencesCommande commande) {
        LocataireId locataire = commande.locataire();
        LocataireVue tenant = registre.parIdentifiant(locataire).orElseThrow(LocataireIntrouvable::new);
        JourReleve moment = JourReleve.a(horloge.maintenant(), new FuseauHoraire(tenant.fuseauHoraire()));
        return releves.ajouter(new ReleveLicences(locataire, moment, new Decompte(mesures.licences().actives(locataire)),
                new Decompte(mesures.sites().actifsLe(locataire, moment.jour()))));
    }

    /** Sources des décomptes, publiées par leurs modules : utilisateurs actifs ({@code identite}), sites actifs ({@code organisation}). */
    public record Mesures(LicencesActives licences, DenombrementSites sites) {
    }
}
