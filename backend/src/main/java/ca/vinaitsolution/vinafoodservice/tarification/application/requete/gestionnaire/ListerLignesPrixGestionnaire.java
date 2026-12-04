package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ListePrixLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerLignesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.LignePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;

import java.util.Arrays;
import java.util.Optional;

/** Lignes d'une liste de prix par page, dans l'ordre du fichier, filtrées par statut (VF-03, CA-12). */
public class ListerLignesPrixGestionnaire {

    static final String STATUT_INCONNU = "tarification.ligne.statut-inconnu";

    private final ListePrixLecture lecture;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;

    public ListerLignesPrixGestionnaire(ListePrixLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite) {
        this.lecture = lecture;
        this.portee = portee;
        this.visibilite = visibilite;
    }

    /**
     * @throws TarificationHorsPortee sans périmètre de lecture, avant toute validation
     * @throws ValidationEchouee    sur {@code statut} s'il ne nomme aucun statut de ligne
     * @throws ListePrixIntrouvable si la liste est inconnue, d'un autre tenant ou hors du périmètre de l'utilisateur
     */
    public Page<LignePrixVue> traiter(ListerLignesPrixRequete requete) {
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.LIRE);
        Optional<StatutLigne> statut = requete.statut().map(ListerLignesPrixGestionnaire::statut);
        if (visibilite.liste(requete.locataire(), perimetre, lecture.liste(requete.locataire(), requete.liste())).isEmpty()) {
            throw new ListePrixIntrouvable();
        }
        return lecture.lignes(requete.locataire(), requete.liste(), statut, requete.pagination());
    }

    private static StatutLigne statut(String nom) {
        return Arrays.stream(StatutLigne.values()).filter(statut -> statut.name().equals(nom)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("statut", STATUT_INCONNU));
    }
}
