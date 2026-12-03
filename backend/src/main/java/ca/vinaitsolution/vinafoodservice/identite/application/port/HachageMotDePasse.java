package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;

/** Hachage adaptatif des mots de passe (Argon2id en production, ADR 0039). */
public interface HachageMotDePasse {

    /** Empreinte salée, différente à chaque appel pour un même mot de passe. */
    EmpreinteMotDePasse hacher(MotDePasse motDePasse);

    boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte);

    /** Vérification d'un même coût contre une empreinte factice : un compte absent répond dans le même temps qu'un compte réel. */
    void verifierFactice(MotDePasse motDePasse);
}
