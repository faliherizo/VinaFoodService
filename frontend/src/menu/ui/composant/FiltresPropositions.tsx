import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useCycles } from "../../application/cas-utilisation/useCycles";
import type { DemandeRecommandations } from "../../domaine/modele/Recommandation";
import { HORIZON_PAR_DEFAUT } from "../../domaine/regle/recommandation";

interface Proprietes {
  readonly demande: DemandeRecommandations;
  readonly strategies: readonly string[];
  /** Erreur de la lecture : ses erreurs de champ (stratégie, horizon) s'affichent sous le champ. */
  readonly erreur: unknown;
  readonly onAfficher: (demande: DemandeRecommandations) => void;
}

/** Cycle (les plus récents de la portée), stratégie, jour de référence et horizon des propositions. */
export function FiltresPropositions({ demande, strategies, erreur, onAfficher }: Proprietes) {
  const { t } = useTranslation();
  const cycles = useCycles("", 1).data?.elements ?? [];
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onAfficher({ cycleId: valeurDuChamp(donnees, "cycle"), strategie: valeurDuChamp(donnees, "strategie"),
      date: valeurDuChamp(donnees, "date"), horizonJours: valeurDuChamp(donnees, "horizonJours").trim() });
  };
  const optionsCycles = cycles.map((cycle) => ({ valeur: cycle.id, libelle: t("menu.recommandation.optionCycle", { nom: cycle.nom,
    etat: t(`menu.etat.${cycle.etat}`) }) }));
  const optionsStrategies = strategies.map((code) => ({ valeur: code,
    libelle: t(`menu.recommandation.strategie.${code}`, { defaultValue: code }) }));
  return (
    <form onSubmit={afficher} noValidate aria-label={t("menu.recommandation.filtres")} className="filtres">
      <ChampSelection key={`cycle-${String(optionsCycles.length)}`} libelle={t("menu.recommandation.cycle")} nom="cycle"
        options={optionsCycles} optionVide={t("menu.recommandation.choisirCycle")} valeurInitiale={demande.cycleId} erreur={null} />
      <ChampSelection key={`strategie-${optionsStrategies.map((option) => option.valeur).join("|")}`}
        libelle={t("menu.recommandation.strategieChamp")} nom="strategie" options={optionsStrategies} valeurInitiale={demande.strategie}
        erreur={erreur} />
      <ChampFormulaire libelle={t("menu.recommandation.date")} aide={t("menu.recommandation.aideDate")} nom="date" type="date"
        valeurInitiale={demande.date} erreur={erreur} />
      <ChampFormulaire libelle={t("menu.recommandation.horizon")} aide={t("menu.recommandation.aideHorizon")} nom="horizonJours"
        type="number" valeurInitiale={demande.horizonJours === "" ? HORIZON_PAR_DEFAUT : demande.horizonJours} erreur={erreur} />
      <button type="submit">{t("menu.recommandation.afficher")}</button>
    </form>
  );
}
