package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des trois ports de la connexion locale ; mêmes garanties que les adaptateurs (suite de contrat). */
public final class ConnexionLocaleMemoire implements ParametresConnexionLocaleRepository, CompteLocalRepository,
        LienReinitialisationRepository {

    private final Map<LocataireId, ParametresConnexionLocale> parametres = new HashMap<>();
    private final Map<List<Object>, CompteLocal> comptes = new HashMap<>();
    private final Map<List<Object>, LienReinitialisation> liens = new HashMap<>();

    @Override
    public void enregistrer(ParametresConnexionLocale nouveaux) {
        parametres.put(nouveaux.locataire(), nouveaux);
    }

    @Override
    public Optional<ParametresConnexionLocale> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire));
    }

    @Override
    public Optional<CompteLocal> charger(LocataireId locataire, UtilisateurId utilisateur) {
        return Optional.ofNullable(comptes.get(List.of(locataire, utilisateur))).map(ConnexionLocaleMemoire::copie);
    }

    @Override
    public Optional<CompteLocal> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        return charger(locataire, utilisateur);
    }

    @Override
    public void enregistrer(CompteLocal compte) {
        comptes.put(List.of(compte.locataire(), compte.utilisateur()), copie(compte));
    }

    @Override
    public void remplacer(LienReinitialisation lien) {
        liens.values().removeIf(existant -> existant.locataire().equals(lien.locataire())
                && (existant.utilisateur().equals(lien.utilisateur()) || existant.estExpire(lien.emisLe())));
        liens.put(List.of(lien.locataire(), lien.empreinte()), lien);
    }

    @Override
    public Optional<LienReinitialisation> parEmpreinte(LocataireId locataire, String empreinte) {
        return Optional.ofNullable(liens.get(List.of(locataire, empreinte)));
    }

    @Override
    public Optional<LienReinitialisation> duCompte(LocataireId locataire, UtilisateurId utilisateur) {
        return liens.values().stream().filter(lien -> lien.locataire().equals(locataire) && lien.utilisateur().equals(utilisateur))
                .findFirst();
    }

    @Override
    public boolean consommer(LienReinitialisation lien) {
        return liens.remove(List.of(lien.locataire(), lien.empreinte())) != null;
    }

    private static CompteLocal copie(CompteLocal compte) {
        return new CompteLocal(compte.locataire(), compte.utilisateur(), compte.courriel(), compte.etat());
    }
}
