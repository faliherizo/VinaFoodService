import { useEffect, useRef, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCycle, useCycles } from "../../application/cas-utilisation/useCycles";
import { useEnregistrerScenario, useScenario, useSimuler } from "../../application/cas-utilisation/useSimulations";
import type { Simulation } from "../../domaine/modele/Simulation";
import { HORIZON_SIMULATION_PAR_DEFAUT, applicationDe, metsDuCycle, nomDuScenario, type ApplicationScenario } from "../../domaine/regle/simulation";
import { ComparaisonScenarios } from "./ComparaisonScenarios";
import { FormulaireSimulation, type SaisieSimulation } from "./FormulaireSimulation";
import { ListeScenarios } from "./ListeScenarios";
import { ResultatSimulation } from "./ResultatSimulation";

/** Ce qu'affiche la carte sous le formulaire : rien, la simulation libre, un scénario relu ou une comparaison. */
type Affichage =
  | { readonly nature: "aucun" }
  | { readonly nature: "libre" }
  | { readonly nature: "scenario"; readonly id: string }
  | { readonly nature: "comparaison"; readonly ids: readonly string[] };

/** Modale de confirmation fournie par la page : un composant n'ouvre pas lui-même une modale. */
export type ModaleApplication = (application: ApplicationScenario, fermer: () => void, annoncer: (texte: string) => void) => ReactNode;

const SAISIE_VIERGE: SaisieSimulation = { cycleId: "", nom: "", date: "", horizon: HORIZON_SIMULATION_PAR_DEFAUT, variations: [] };

interface ProprietesScenario {
  readonly simulation: ReturnType<typeof useScenario>;
  readonly peutEcrire: boolean;
  readonly onAppliquer: (application: ApplicationScenario, commande: HTMLElement) => void;
}

/** Ce qui empêche d'appliquer le scénario relu : rien à appliquer, ou cycle figé. */
function MotifNonApplicable({ simulation }: { readonly simulation: Simulation }) {
  const { t } = useTranslation();
  return <p>{t(simulation.modifiable ? "menu.simulation.application.sansRemplacement" : "menu.simulation.application.nonModifiable")}</p>;
}

/** Scénario relu : chargement, erreur annoncée, ou ses résultats recalculés et, si possible, « Appliquer au cycle ». */
function ScenarioRelu({ simulation, peutEcrire, onAppliquer }: ProprietesScenario) {
  const { t, i18n } = useTranslation();
  if (simulation.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (simulation.isError) return <AlerteErreur erreur={simulation.error} />;
  const nom = nomDuScenario(simulation.data);
  const application = applicationDe(simulation.data);
  return (
    <>
      <h3>{t("menu.simulation.scenarioRelu", { nom })}</h3>
      <ResultatSimulation simulation={simulation.data} t={t} langue={i18n.language} />
      {peutEcrire && application !== null && (
        <div className="actions">
          <button type="button" onClick={(evenement) => onAppliquer(application, evenement.currentTarget)}>
            {t("menu.simulation.application.commande", { nom })}
          </button>
        </div>
      )}
      {peutEcrire && application === null && <MotifNonApplicable simulation={simulation.data} />}
    </>
  );
}

interface ProprietesAffichage {
  readonly affichage: Affichage;
  readonly saisie: SaisieSimulation;
  readonly simulation: Simulation | undefined;
  readonly peutEcrire: boolean;
  readonly onAffichage: (affichage: Affichage) => void;
  readonly onAppliquer: (application: ApplicationScenario, commande: HTMLElement) => void;
}

/** Sous le formulaire : la simulation libre, le scénario relu ou la comparaison, puis les scénarios enregistrés du cycle. */
function Affichages({ affichage, saisie, simulation, peutEcrire, onAffichage, onAppliquer }: ProprietesAffichage) {
  const { t, i18n } = useTranslation();
  const relu = useScenario(saisie.cycleId, affichage.nature === "scenario" ? affichage.id : "");
  if (saisie.cycleId === "") return <p>{t("menu.simulation.choisir")}</p>;
  return (
    <>
      {affichage.nature === "libre" && simulation !== undefined && <ResultatSimulation simulation={simulation} t={t} langue={i18n.language} />}
      {affichage.nature === "scenario" && <ScenarioRelu simulation={relu} peutEcrire={peutEcrire} onAppliquer={onAppliquer} />}
      {affichage.nature === "comparaison" && <ComparaisonScenarios cycleId={saisie.cycleId} scenarios={affichage.ids} />}
      <section aria-labelledby="titre-scenarios">
        <h3 id="titre-scenarios">{t("menu.simulation.scenarios.titre")}</h3>
        <ListeScenarios cycleId={saisie.cycleId} onRelire={(id) => onAffichage({ nature: "scenario", id })}
          onComparer={(ids) => onAffichage({ nature: "comparaison", ids })} />
      </section>
    </>
  );
}

interface Proprietes {
  /** `menu.ecrire` : enregistrer et appliquer un scénario (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
  readonly modaleApplication: ModaleApplication;
}

/** Simuler et enregistrer : chaque action efface l'annonce et l'erreur de la précédente. */
function useActions(saisie: SaisieSimulation, onAffichage: (affichage: Affichage) => void, onAnnonce: (texte: string) => void) {
  const { t } = useTranslation();
  const simuler = useSimuler();
  const enregistrer = useEnregistrerScenario();
  const demande = { cycleId: saisie.cycleId, date: saisie.date, horizonJours: saisie.horizon, variations: saisie.variations };
  const repartir = () => { simuler.reset(); enregistrer.reset(); onAnnonce(""); };
  return {
    simuler, repartir, erreur: enregistrer.error ?? simuler.error, occupe: simuler.isPending || enregistrer.isPending,
    lancer: () => {
      repartir();
      simuler.mutate(demande, { onSuccess: () => { onAffichage({ nature: "libre" }); onAnnonce(t("menu.simulation.calculee")); } });
    },
    sauver: () => {
      repartir();
      enregistrer.mutate({ nom: saisie.nom, demande }, { onSuccess: () => onAnnonce(t("menu.simulation.enregistre", { nom: saisie.nom.trim() })) });
    },
  };
}

/**
 * Carte « Simulation de scénarios » (VF-20, EF-28 ; ADR 0104, 0151 ; maquette 10) : « Lancer la simulation » ne modifie aucune
 * donnée réelle ; un scénario s'enregistre, se relit recalculé, se compare (2 ou 3) et ses remplacements de mets s'appliquent au
 * cycle, sur confirmation ; le focus revient ensuite à la commande qui a ouvert la confirmation.
 */
export function CarteSimulation({ peutEcrire, modaleApplication }: Proprietes) {
  const { t } = useTranslation();
  const cycles = useCycles("", 1).data?.elements ?? [];
  const [saisie, setSaisie] = useState(SAISIE_VIERGE);
  const [affichage, setAffichage] = useState<Affichage>({ nature: "aucun" });
  const [annonce, setAnnonce] = useState("");
  const [aAppliquer, setAAppliquer] = useState<ApplicationScenario | null>(null);
  const origine = useRef<HTMLElement | null>(null);
  const actions = useActions(saisie, setAffichage, setAnnonce);
  const metsCycle = metsDuCycle(useCycle(saisie.cycleId).data);
  useEffect(() => {
    if (aAppliquer === null) origine.current?.focus();
  }, [aAppliquer]);
  const choisirCycle = (cycleId: string) => { actions.repartir(); setSaisie({ ...saisie, cycleId }); setAffichage({ nature: "aucun" }); };
  const appliquee = (texte: string) => { setAnnonce(texte); setAffichage({ nature: "aucun" }); };
  return (
    <section aria-labelledby="titre-simulation" className="carte-simulation">
      <h2 id="titre-simulation">{t("menu.simulation.titre")}</h2>
      <p>{t("menu.simulation.sansEffet")}</p>
      <FormulaireSimulation saisie={saisie} cycles={cycles} metsCycle={metsCycle} denrees={actions.simuler.data?.denrees ?? []}
        contingents={actions.simuler.data?.contingents ?? []} erreur={actions.erreur} occupe={actions.occupe} peutEcrire={peutEcrire} onCycle={choisirCycle} onSaisie={setSaisie}
        onLancer={actions.lancer} onEnregistrer={actions.sauver} />
      <p role="status">{actions.simuler.isPending ? t("menu.simulation.enCours") : annonce}</p>
      {actions.erreur !== null && <AlerteErreur erreur={actions.erreur} />}
      <Affichages affichage={affichage} saisie={saisie} simulation={actions.simuler.data} peutEcrire={peutEcrire} onAffichage={setAffichage}
        onAppliquer={(application, commande) => { origine.current = commande; setAAppliquer(application); }} />
      {aAppliquer !== null && modaleApplication(aAppliquer, () => setAAppliquer(null), appliquee)}
    </section>
  );
}
