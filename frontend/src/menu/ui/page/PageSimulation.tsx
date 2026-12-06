import { CarteSimulation, type ModaleApplication } from "../composant/CarteSimulation";
import { ModaleAppliquerScenario } from "../modale/ModaleAppliquerScenario";

interface Proprietes {
  /** `menu.ecrire` : enregistrer et appliquer un scénario. */
  readonly peutEcrire: boolean;
}

const MODALE_APPLICATION: ModaleApplication = (application, fermer, annoncer) => (
  <ModaleAppliquerScenario application={application} onFermer={fermer} onApplique={annoncer} />
);

/**
 * Volet « Simulation » de l'écran des recommandations (VF-20, EF-28 ; maquette 10), composé dans la page par l'application : la
 * simulation n'écrit rien ; enregistrer et appliquer exigent `menu.ecrire`, les montants `cout.lire` (le serveur les retire).
 */
export function PageSimulation({ peutEcrire }: Proprietes) {
  return <CarteSimulation peutEcrire={peutEcrire} modaleApplication={MODALE_APPLICATION} />;
}
