/** Profil proposé par la connexion de démonstration (ADR 0018) : code, libellés par langue, portée. */
export interface ProfilConnexion {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly portee: "locataire" | "plateforme";
}

/** Fournisseur d'identité vers lequel rediriger : émetteur, client public et étendue d'API à demander (MT-12 a). */
export interface CibleConnexion {
  readonly emetteur: string;
  readonly client: string;
  readonly etendue: string;
}

/** Organisation proposée dans la liste de la page Connexion (MT-12 b) : code du lien direct et nom. */
export interface OrganisationListee {
  readonly code: string;
  readonly nom: string;
}

/** Organisation atteinte par son lien direct (MT-12, règle 7) : nom affiché et fournisseur de connexion. */
export interface OrganisationConnexion {
  readonly code: string;
  readonly nom: string;
  readonly cible: CibleConnexion;
}
