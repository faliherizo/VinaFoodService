import type { EtatReseau } from "../commun/application/port/EtatReseau";

/** Réseau de test : basculé par le test, qui avise les abonnés. */
export class ReseauFactice implements EtatReseau {
  private readonly ecouteurs = new Set<() => void>();

  constructor(private enLigne = true) {}

  estEnLigne(): boolean {
    return this.enLigne;
  }

  abonner(ecouteur: () => void): () => void {
    this.ecouteurs.add(ecouteur);
    return () => { this.ecouteurs.delete(ecouteur); };
  }

  basculer(enLigne: boolean): void {
    this.enLigne = enLigne;
    this.ecouteurs.forEach((ecouteur) => { ecouteur(); });
  }

  abonnes(): number {
    return this.ecouteurs.size;
  }
}
