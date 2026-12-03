import type { CycleSession, MotifFermeture } from "../../application/port/CycleSession";
import type { PorteeSession } from "../../application/port/FournisseurJeton";
import type { Session } from "../../application/port/Session";

interface Revendications {
  readonly locataire?: string;
  readonly iss?: string;
  readonly portee?: string;
  readonly permissions?: readonly string[];
  readonly exp?: number;
}

/** Stockage de l'onglet (`sessionStorage`) : la session ne survit pas à la fermeture de l'onglet et ne passe à aucun autre. */
export interface StockageSession {
  getItem(cle: string): string | null;
  setItem(cle: string, valeur: string): void;
}

/** Clé du jeton dans l'onglet ; une valeur vide marque une session fermée, que le jeton initial ne rouvre pas. */
export const CLE_JETON = "vinafood.jeton-developpement";

/**
 * Session de l'onglet (MT-02 ter, ADR 0018) : jeton ouvert par la page de connexion (émetteur de démonstration, puis fournisseur
 * d'identité du tenant, MT-02), ou jeton initial de développement (`VITE_JETON_DEVELOPPEMENT`, conteneur de démonstration).
 * Le jeton n'est jamais vérifié ici (le serveur en juge) : seule son expiration est lue pour ne pas afficher de page sans session.
 */
export class AuthentificationNavigateur implements Session, CycleSession {
  private readonly ecouteurs = new Set<() => void>();
  private motif: MotifFermeture | null = null;

  constructor(
    private readonly stockage: StockageSession,
    private readonly jetonInitial: string,
    private readonly maintenant: () => number = Date.now,
  ) {}

  jeton(): string {
    return this.stockage.getItem(CLE_JETON) ?? this.jetonInitial;
  }

  /**
   * Tenant de la session, préfixe des clés de cache. Le jeton du fournisseur d'une organisation (MT-12 a) n'en porte pas : son émetteur,
   * propre à l'organisation (ADR 0036), en tient lieu.
   */
  locataire(): string {
    const revendications = this.revendications();
    return revendications.locataire ?? revendications.iss ?? "";
  }

  portee(): PorteeSession {
    return this.revendications().portee === "plateforme" ? "plateforme" : "locataire";
  }

  permissionsPlateforme(): readonly string[] {
    return this.portee() === "plateforme" ? this.revendications().permissions ?? [] : [];
  }

  estOuverte(): boolean {
    const expiration = this.revendications().exp;
    return expiration !== undefined && expiration * 1000 > this.maintenant();
  }

  ouvrir(jeton: string): void {
    this.stockage.setItem(CLE_JETON, jeton);
    this.motif = null;
    this.aviser();
  }

  fermer(motif: MotifFermeture): void {
    this.stockage.setItem(CLE_JETON, "");
    this.motif = motif;
    this.aviser();
  }

  motifFermeture(): MotifFermeture | null {
    return this.motif;
  }

  abonner(ecouteur: () => void): () => void {
    this.ecouteurs.add(ecouteur);
    return () => {
      this.ecouteurs.delete(ecouteur);
    };
  }

  private aviser(): void {
    this.ecouteurs.forEach((ecouteur) => {
      ecouteur();
    });
  }

  /** Charge du jeton ; un jeton absent ou illisible n'apporte aucune revendication (session non ouverte). */
  private revendications(): Revendications {
    const charge = this.jeton().split(".")[1];
    if (charge === undefined) return {};
    try {
      return JSON.parse(atob(charge.replace(/-/g, "+").replace(/_/g, "/"))) as Revendications;
    } catch {
      return {};
    }
  }
}
