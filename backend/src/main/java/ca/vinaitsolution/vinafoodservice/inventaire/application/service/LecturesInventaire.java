package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ParametresInventaireLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PrisesLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;

import java.util.Objects;
import java.util.Optional;

/** Ports de lecture de l'inventaire et annuaire des auteurs, regroupés pour les gestionnaires de requête. */
public record LecturesInventaire(MouvementsLecture mouvements, PrisesLecture prises, ParametresInventaireLecture parametres,
                                 AnnuaireAuteurs annuaire) {

    /** Paramètres sans enregistrement : seuil de 10 %, comptage à l'aveugle, délai d'échéance de 3 jours, version 0. */
    public static final ParametresInventaireVue PAR_DEFAUT = new ParametresInventaireVue(SeuilEcart.PAR_DEFAUT.pourcentage(), true,
            DelaiEcheance.PAR_DEFAUT.jours(), 0);

    public LecturesInventaire {
        Objects.requireNonNull(mouvements, "mouvements");
        Objects.requireNonNull(prises, "prises");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(annuaire, "annuaire");
    }

    public ParametresInventaireVue parametresCourants(LocataireId locataire) {
        return parametres.parametres(locataire).orElse(PAR_DEFAUT);
    }

    /** Nom affiché d'une personne du tenant désignée par son sujet ; vide si aucun compte ne le porte. */
    public Optional<String> nom(LocataireId locataire, String sujet) {
        return annuaire.nomAffiche(locataire, new Acteur(sujet));
    }

    public PriseVue prise(LocataireId locataire, PriseLueVue prise) {
        return new PriseVue(prise, nom(locataire, prise.commenceePar()), parametresCourants(locataire));
    }
}
