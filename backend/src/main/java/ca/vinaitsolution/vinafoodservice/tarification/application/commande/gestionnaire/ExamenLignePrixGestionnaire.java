package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

import java.util.Optional;

/**
 * Socle de l'examen d'une ligne en quarantaine (VF-03, CA-7 ; ADR 0040) : la liste se charge dans la portée (403 hors portée, 404
 * inconnue ou d'un autre tenant), la ligne s'examine sur la version lue, l'enregistrement est conditionnel et la nouvelle version
 * est rendue.
 */
public abstract class ExamenLignePrixGestionnaire {

    private final ListePrixRepository listes;
    private final PorteeTarification portee;
    private final Horloge horloge;

    protected ExamenLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        this.listes = listes;
        this.portee = portee;
        this.horloge = horloge;
    }

    /** Ligne visée : tenant, liste et numéro. */
    protected record LigneVisee(LocataireId locataire, ListePrixId liste, int numero) {
    }

    /** Fournisseur de la liste visée, lu dans la portée (403 hors portée, 404 inconnue ou d'un autre tenant). */
    protected final FournisseurId fournisseurDe(LigneVisee ligne) {
        portee.exiger(PermissionTarification.ECRIRE);
        return listes.charger(ligne.locataire(), ligne.liste()).orElseThrow(ListePrixIntrouvable::new).entete().provenance().fournisseur();
    }

    protected final VersionEnregistreeVue examiner(LigneVisee ligne, Optional<MotifRejet> motif, VersionAgregat versionLue,
                                                   Acteur auteur) {
        portee.exiger(PermissionTarification.ECRIRE);
        ListePrix courante = listes.charger(ligne.locataire(), ligne.liste()).orElseThrow(ListePrixIntrouvable::new);
        ListePrix examinee = courante.examiner(ligne.numero(), motif, new Modification(versionLue, auteur, horloge.maintenant()));
        listes.mettreAJour(examinee, versionLue);
        return new VersionEnregistreeVue(examinee.revision().version().numero());
    }
}
