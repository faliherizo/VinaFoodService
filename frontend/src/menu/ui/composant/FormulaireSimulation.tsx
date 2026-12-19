import { useTranslation } from "react-i18next";
import type { CycleResume } from "../../domaine/modele/Cycle";
import type { ContingentSimule, DenreeSimulee, SaisieVariation } from "../../domaine/modele/Simulation";
import { ChampControle } from "./ChampControle";
import { EditeurVariations } from "./EditeurVariations";

/** Saisie du formulaire de simulation, champs en texte (vide : valeur par défaut du serveur). */
export interface SaisieSimulation {
  readonly cycleId: string;
  readonly nom: string;
  readonly date: string;
  readonly horizon: string;
  readonly variations: readonly SaisieVariation[];
}

type Traduction = ReturnType<typeof useTranslation>["t"];

interface ProprietesChamps {
  readonly saisie: SaisieSimulation;
  readonly erreur: unknown;
  readonly t: Traduction;
  readonly onSaisie: (saisie: SaisieSimulation) => void;
}

/** Nom du scénario, puis période simulée : premier jour et nombre de jours. */
function ChampsScenario({ saisie, erreur, t, onSaisie }: ProprietesChamps) {
  return (
    <>
      <ChampControle libelle={t("menu.simulation.nom")} chemin="nom" erreur={erreur} t={t} aide={t("menu.simulation.aideNom")}>
        {(id, description, invalide) => (
          <input id={id} type="text" maxLength={120} value={saisie.nom} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => onSaisie({ ...saisie, nom: evenement.currentTarget.value })} />
        )}
      </ChampControle>
      <ChampControle libelle={t("menu.simulation.date")} chemin="date" erreur={erreur} t={t} aide={t("menu.simulation.aideDate")}>
        {(id, description, invalide) => (
          <input id={id} type="date" value={saisie.date} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => onSaisie({ ...saisie, date: evenement.currentTarget.value })} />
        )}
      </ChampControle>
      <ChampControle libelle={t("menu.simulation.horizon")} chemin="horizonJours" erreur={erreur} t={t} aide={t("menu.simulation.aideHorizon")}>
        {(id, description, invalide) => (
          <input id={id} type="number" min={1} max={28} value={saisie.horizon} aria-invalid={invalide} aria-describedby={description}
            onChange={(evenement) => onSaisie({ ...saisie, horizon: evenement.currentTarget.value })} />
        )}
      </ChampControle>
    </>
  );
}

interface Proprietes {
  readonly saisie: SaisieSimulation;
  readonly cycles: readonly CycleResume[];
  readonly metsCycle: readonly { readonly id: string; readonly nom: string }[];
  /** Denrées de la dernière simulation : celles dont on peut faire varier le prix. */
  readonly denrees: readonly DenreeSimulee[];
  /** Contingents de la dernière simulation : ceux dont on peut faire varier les seules présences (VF-42). */
  readonly contingents: readonly ContingentSimule[];
  readonly erreur: unknown;
  /** Une simulation ou un enregistrement est en cours : les commandes attendent. */
  readonly occupe: boolean;
  /** `menu.ecrire` : « Enregistrer le scénario » est offert. */
  readonly peutEcrire: boolean;
  readonly onCycle: (cycleId: string) => void;
  readonly onSaisie: (saisie: SaisieSimulation) => void;
  readonly onLancer: () => void;
  readonly onEnregistrer: () => void;
}

/** Formulaire de la simulation (maquette 10) : cycle, nom, période, variations ; lancer ou enregistrer. */
export function FormulaireSimulation(proprietes: Proprietes) {
  const { saisie, cycles, metsCycle, denrees, contingents, erreur, occupe, peutEcrire, onCycle, onSaisie, onLancer, onEnregistrer } = proprietes;
  const { t } = useTranslation();
  const sansCycle = saisie.cycleId === "";
  return (
    <form onSubmit={(evenement) => { evenement.preventDefault(); onLancer(); }} noValidate aria-label={t("menu.simulation.formulaire")}
      className="formulaire-simulation">
      <ChampControle libelle={t("menu.simulation.cycle")} chemin="cycle" erreur={null} t={t}>
        {(id, description) => (
          <select id={id} value={saisie.cycleId} aria-describedby={description} onChange={(evenement) => onCycle(evenement.currentTarget.value)}>
            <option value="">{t("menu.recommandation.choisirCycle")}</option>
            {cycles.map((cycle) => <option key={cycle.id} value={cycle.id}>{t("menu.recommandation.optionCycle", { nom: cycle.nom,
              etat: t(`menu.etat.${cycle.etat}`) })}</option>)}
          </select>
        )}
      </ChampControle>
      <ChampsScenario saisie={saisie} erreur={erreur} t={t} onSaisie={onSaisie} />
      <fieldset className="pleine-largeur">
        <legend>{t("menu.simulation.variations")}</legend>
        <EditeurVariations variations={saisie.variations} metsCycle={metsCycle} denrees={denrees} contingents={contingents} erreur={erreur}
          onChanger={(variations) => onSaisie({ ...saisie, variations })} />
      </fieldset>
      <div className="actions pleine-largeur">
        <button type="submit" disabled={sansCycle || occupe}>{t("menu.simulation.lancer")}</button>
        {peutEcrire && <button type="button" disabled={sansCycle || occupe} onClick={onEnregistrer}>{t("menu.simulation.enregistrer")}</button>}
      </div>
    </form>
  );
}
