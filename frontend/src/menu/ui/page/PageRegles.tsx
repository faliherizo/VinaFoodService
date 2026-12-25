import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useReferencesComposition } from "../../application/cas-utilisation/useComposition";
import { useRegles, useStrategies } from "../../application/cas-utilisation/useRegles";
import type { MetsClasse, ReferencesMenu, Regle, Strategie } from "../../domaine/modele/Composition";
import { CarteCoutConvive } from "../composant/CarteCoutConvive";
import { CarteFamillesMets } from "../composant/CarteFamillesMets";
import { TableauRegles } from "../composant/TableauRegles";
import { ModaleFamillesMets } from "../modale/ModaleFamillesMets";
import { ModaleRegle } from "../modale/ModaleRegle";

interface Proprietes {
  /** `menu.configurer` sur tout le tenant : règles et familles modifiables (le serveur refuse de toute façon). */
  readonly peutConfigurer: boolean;
  /** `cout.lire` : renvoi vers les intervalles de coût (VF-06). */
  readonly peutLireCouts: boolean;
}

type Modale =
  | { readonly nature: "regle"; readonly regle?: Regle }
  | { readonly nature: "familles"; readonly mets: MetsClasse };

interface ProprietesModale {
  readonly modale: Modale;
  readonly strategies: readonly Strategie[];
  readonly references: ReferencesMenu;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, strategies, references, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "regle":
      return <ModaleRegle strategies={strategies} references={references} regle={modale.regle} onFermer={onFermer} />;
    case "familles":
      return <ModaleFamillesMets mets={modale.mets} references={references} onFermer={onFermer} />;
  }
}

interface ProprietesListe {
  readonly references: ReferencesMenu;
  readonly onModifier?: ((regle: Regle) => void) | undefined;
}

/** États de la liste des règles : chargement, erreur annoncée, aucune règle, tableau. */
function ListeRegles({ references, onModifier }: ProprietesListe) {
  const { t } = useTranslation();
  const regles = useRegles();
  if (regles.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (regles.isError) return <AlerteErreur erreur={regles.error} />;
  if (regles.data.length === 0) return <p>{t("menu.regles.aucune")}</p>;
  return <TableauRegles regles={regles.data} references={references} onModifier={onModifier} />;
}

/** « Ajouter une règle », offerte avec `menu.configurer` dès qu'une stratégie est lue. */
function AjoutRegle({ strategies, onAjouter }: { readonly strategies: readonly Strategie[]; readonly onAjouter: () => void }) {
  const { t } = useTranslation();
  return (
    <div className="actions">
      <button type="button" disabled={strategies.length === 0} onClick={onAjouter}>{t("menu.regles.ajouter")}</button>
    </div>
  );
}

/** Ouvertures de modale offertes avec `menu.configurer` ; sans elle, aucune. */
function ouvertures(peutConfigurer: boolean, ouvrir: (modale: Modale) => void) {
  if (!peutConfigurer) return { modifier: undefined, classer: undefined };
  return {
    modifier: (regle: Regle) => ouvrir({ nature: "regle", regle }),
    classer: (mets: MetsClasse) => ouvrir({ nature: "familles", mets }),
  };
}

/** Règles de composition du tenant et familles des mets (VF-08, maquette 09, ADR 0119). */
export function PageRegles({ peutConfigurer, peutLireCouts }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  const strategies = useStrategies();
  const references = useReferencesComposition();
  const refs: ReferencesMenu = references.data ?? { typesSite: [], typesRepas: [], familles: [], typesPlat: [] };
  const offertes = strategies.data ?? [];
  const { modifier, classer } = ouvertures(peutConfigurer, setModale);
  return (
    <main>
      <h1>{t("menu.regles.titre")}</h1>
      <p>{t("menu.regles.explication")}</p>
      {strategies.isError && <AlerteErreur erreur={strategies.error} />}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {peutConfigurer && <AjoutRegle strategies={offertes} onAjouter={() => setModale({ nature: "regle" })} />}
      <ListeRegles references={refs} onModifier={modifier} />
      {peutLireCouts && <p><Link to="/planification/couts">{t("menu.regles.intervalles")}</Link></p>}
      <CarteCoutConvive peutConfigurer={peutConfigurer} />
      <CarteFamillesMets references={refs} onClasser={classer} />
      {modale !== null && <ModaleCourante modale={modale} strategies={offertes} references={refs} onFermer={() => setModale(null)} />}
    </main>
  );
}
