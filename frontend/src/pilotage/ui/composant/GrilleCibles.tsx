import { useId } from "react";
import type { CibleAbonnement, SiteAbonnable, TypeAlerte } from "../../domaine/modele/Alerte";
import { basculer, estCochee } from "../../domaine/regle/abonnements";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface ProprietesGroupe {
  readonly legende: string;
  readonly siteId: string | null;
  readonly types: readonly TypeAlerte[];
  readonly cibles: readonly CibleAbonnement[];
  readonly formats: FormatsAlertes;
  readonly onChanger: (cibles: CibleAbonnement[]) => void;
}

/** Types cochables d'un site, ou de tous les sites quand `siteId` est nul. */
function Groupe({ legende, siteId, types, cibles, formats, onChanger }: ProprietesGroupe) {
  const id = useId();
  return (
    <fieldset className="champ-formulaire">
      <legend>{legende}</legend>
      <div className="cases-filtre">
        {types.map((type) => {
          const cible = { siteId, type };
          return (
            <div className="case" key={type}>
              <input id={`${id}-${type}`} type="checkbox" checked={estCochee(cibles, cible)}
                onChange={(evenement) => { onChanger(basculer(cibles, cible, evenement.currentTarget.checked)); }} />
              <label htmlFor={`${id}-${type}`}>{formats.t(`pilotage.alertes.type.${type}`)}</label>
            </div>
          );
        })}
      </div>
    </fieldset>
  );
}

interface Proprietes {
  readonly sites: readonly SiteAbonnable[];
  /** Types proposés pour « tous les sites », sous la légende donnée. */
  readonly tousTypes: readonly TypeAlerte[];
  readonly legendeTous: string;
  readonly cibles: readonly CibleAbonnement[];
  readonly formats: FormatsAlertes;
  readonly onChanger: (cibles: CibleAbonnement[]) => void;
}

/** Cibles d'un abonnement (VF-50) : types suivis sur tous les sites, puis site par site. */
export function GrilleCibles({ sites, tousTypes, legendeTous, cibles, formats, onChanger }: Proprietes) {
  return (
    <div className="grille-cibles">
      <Groupe legende={legendeTous} siteId={null} types={tousTypes} cibles={cibles}
        formats={formats} onChanger={onChanger} />
      {sites.map((site) => (
        <Groupe key={site.id} legende={site.nom} siteId={site.id} types={site.types} cibles={cibles} formats={formats} onChanger={onChanger} />
      ))}
    </div>
  );
}
