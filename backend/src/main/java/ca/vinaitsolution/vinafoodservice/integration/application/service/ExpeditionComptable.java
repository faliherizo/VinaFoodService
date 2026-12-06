package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CapaciteComptableNonOfferte;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.time.Instant;
import java.util.Optional;

/**
 * Essai d'envoi d'un fait réservé au système comptable (VF-27, ENF-04 ; ADR 0161), hors transaction : connecteur retiré, désactivé ou
 * qui n'assure plus cet envoi, et code comptable manquant font échouer l'essai (repris, puis abandonné et relançable) ; un disjoncteur
 * ouvert le diffère sans le compter ; un accusé termine l'envoi. Les codes sont résolus à l'essai, non à la programmation.
 */
public class ExpeditionComptable {

    private final ConnecteurComptableRepository connecteurs;
    private final EnvoiComptableRepository envois;
    private final Sources sources;
    private final Suivi suivi;

    /** Stratégies offertes et correspondances du tenant. */
    public record Sources(PasserellesComptables passerelles, CorrespondanceRepository correspondances) {
    }

    /** Suivi des appels et horloge. */
    public record Suivi(SuiviComptable appels, Horloge horloge) {
    }

    public ExpeditionComptable(ConnecteurComptableRepository connecteurs, EnvoiComptableRepository envois, Sources sources, Suivi suivi) {
        this.connecteurs = connecteurs;
        this.envois = envois;
        this.sources = sources;
        this.suivi = suivi;
    }

    public void expedier(EnvoiComptable envoi) {
        Instant maintenant = suivi.horloge().maintenant();
        Optional<ConnecteurComptable> connecteur = connecteurs.charger(envoi.locataire())
                .filter(trouve -> trouve.assure(envoi.objet().type().capacite()));
        if (connecteur.isEmpty()) {
            envois.enregistrer(envoi.echouer(CapaciteComptableNonOfferte.CODE, maintenant, suivi.appels().politique()));
            return;
        }
        try {
            EcritureSortanteVue ecriture = ecriture(envoi, sources.correspondances().table(envoi.locataire()));
            suivi.appels().executer(connecteur.get(), () -> {
                sources.passerelles().exiger(connecteur.get().parametres().protocole()).envoyer(connecteur.get(), ecriture);
                return ecriture;
            });
            envois.enregistrer(envoi.reussir(suivi.horloge().maintenant()));
        } catch (CorrespondanceAbsente absente) {
            envois.enregistrer(envoi.echouer(absente.code(), maintenant, suivi.appels().politique()));
        } catch (EchangeEchoue echec) {
            envois.enregistrer(EchangeEchoue.DISJONCTEUR.equals(echec.code())
                    ? envoi.differer(maintenant.plus(suivi.appels().politique().pauseDisjoncteur()))
                    : envoi.echouer(echec.code(), maintenant, suivi.appels().politique()));
        }
    }

    static EcritureSortanteVue ecriture(EnvoiComptable envoi, TableCorrespondances table) {
        EnvoiComptable.Contenu contenu = envoi.objet().contenu();
        return new EcritureSortanteVue(envoi.objet().type().name(), envoi.cleIdempotence(), envoi.objet().reference(),
                new EcritureSortanteVue.ImputationSortante(table.externe(TypeCorrespondance.CENTRE_COUTS, contenu.site()),
                        table.externe(TypeCorrespondance.FOURNISSEUR, contenu.fournisseur()), contenu.date()),
                new EcritureSortanteVue.SommeSortante(contenu.montant(), contenu.devise()));
    }
}
