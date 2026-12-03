package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireModesConnexionRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ModesConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;

import java.util.Optional;

/**
 * Modes de connexion d'une organisation (EF-30) : compte local, annuaire, ou les deux. Organisation inconnue ou inactive : compte local
 * seul — la réponse d'un organisme sans annuaire —, pour ne pas révéler quelles organisations existent.
 */
public class LireModesConnexionGestionnaire {

    static final ModesConnexionVue PAR_DEFAUT = new ModesConnexionVue(true, false);

    private final CodesLocataires codes;
    private final ParametresConnexionLocaleRepository locale;
    private final ParametresAnnuaireRepository annuaire;

    public LireModesConnexionGestionnaire(CodesLocataires codes, ParametresConnexionLocaleRepository locale,
                                          ParametresAnnuaireRepository annuaire) {
        this.codes = codes;
        this.locale = locale;
        this.annuaire = annuaire;
    }

    public Optional<ModesConnexionVue> traiter(LireModesConnexionRequete requete) {
        return Optional.of(codes.actifParCode(requete.organisation().valeur())
                .map(tenant -> new ModesConnexionVue(locale.charger(tenant).filter(ParametresConnexionLocale::estActive).isPresent(),
                        annuaire.charger(tenant).active().isPresent()))
                .filter(modes -> modes.locale() || modes.annuaire()).orElse(PAR_DEFAUT));
    }
}
