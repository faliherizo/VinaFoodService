import type { MotifFermeture } from "../commun/application/port/CycleSession";
import type { PorteeSession } from "../commun/application/port/FournisseurJeton";
import type { Session } from "../commun/application/port/Session";

interface Etat {
  readonly jeton: string;
  readonly locataire: string;
  readonly portee: PorteeSession;
  readonly permissionsPlateforme: readonly string[];
}

/** Session de test : ouverte avec l'état donné, fermée par la déconnexion ou un refus ; une ouverture reprend l'état initial. */
export class SessionFactice implements Session {
  private ouverte: boolean;
  private motif: MotifFermeture | null = null;
  private readonly ecouteurs = new Set<() => void>();

  constructor(private readonly etat: Etat, estOuverte = true) {
    this.ouverte = estOuverte;
  }

  jeton(): string {
    return this.ouverte ? this.etat.jeton : "";
  }

  locataire(): string {
    return this.etat.locataire;
  }

  portee(): PorteeSession {
    return this.etat.portee;
  }

  permissionsPlateforme(): readonly string[] {
    return this.etat.permissionsPlateforme;
  }

  estOuverte(): boolean {
    return this.ouverte;
  }

  ouvrir(): void {
    this.ouverte = true;
    this.motif = null;
    this.ecouteurs.forEach((ecouteur) => { ecouteur(); });
  }

  fermer(motif: MotifFermeture): void {
    this.ouverte = false;
    this.motif = motif;
    this.ecouteurs.forEach((ecouteur) => { ecouteur(); });
  }

  motifFermeture(): MotifFermeture | null {
    return this.motif;
  }

  abonner(ecouteur: () => void): () => void {
    this.ecouteurs.add(ecouteur);
    return () => { this.ecouteurs.delete(ecouteur); };
  }
}
