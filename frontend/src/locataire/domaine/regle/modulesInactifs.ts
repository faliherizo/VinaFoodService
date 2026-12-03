import type { ModuleLocataire } from "../modele/Locataire";

/** Modules à désactiver : ceux hors socle que l'opératrice n'a pas cochés (un module du socle reste toujours actif). */
export function modulesInactifs(modules: readonly ModuleLocataire[], coches: readonly string[]): readonly string[] {
  return modules.filter((module) => !module.estSocle && !coches.includes(module.code)).map((module) => module.code);
}
