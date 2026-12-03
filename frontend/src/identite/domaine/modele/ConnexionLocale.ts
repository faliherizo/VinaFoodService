/** Connexion par compte local (VM-02, ADR 0039) : organisation désignée par son code, identifiant et mot de passe saisis. */
export interface IdentifiantsLocaux {
  readonly organisation: string;
  readonly identifiant: string;
  readonly motDePasse: string;
}

/** Demande d'un lien de réinitialisation : la réponse est la même, que le compte existe ou non (anti-énumération). */
export interface DemandeReinitialisation {
  readonly organisation: string;
  readonly identifiant: string;
}

/** Nouveau mot de passe défini par le jeton du lien reçu par courriel (usage unique, expirant). */
export interface DefinitionMotDePasse {
  readonly organisation: string;
  readonly jeton: string;
  readonly motDePasse: string;
}

/** Politique de mot de passe annoncée avant la saisie (DV-4.6) ; seule la longueur minimale est réglée par le tenant. */
export interface PolitiqueMotDePasse {
  readonly longueurMinimale: number;
}
