import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirComplementAide } from "../../application/cas-utilisation/useAide";
import { LANGUES_AIDE, type BlocAide, type ComplementAide } from "../../domaine/modele/Aide";
import { blocsSaisis, EditeurBlocsAide } from "../composant/EditeurBlocsAide";

interface Proprietes {
  /** Complément modifié ; absent : nouveau, l'écran se choisit dans la liste. */
  readonly complement?: ComplementAide;
  readonly cles: readonly string[];
  readonly onFermer: () => void;
}

type BlocsParLangue = Readonly<Record<string, readonly BlocAide[]>>;

/** Blocs de chaque langue relus dans le formulaire : types connus de l'éditeur, valeurs saisies. */
function blocsDuFormulaire(formulaire: HTMLFormElement, blocs: BlocsParLangue): BlocsParLangue {
  const donnees = new FormData(formulaire);
  return Object.fromEntries(LANGUES_AIDE.map((langue) => [langue, blocsSaisis(donnees, langue, blocs[langue] ?? [])]));
}

/** Complément d'aide d'un écran (MT-11, règle 4, UI-66) : blocs en fr-CA (requis) et en-CA ; l'API désigne le bloc fautif (CA-5). */
export function ModaleComplementAide({ complement, cles, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useDefinirComplementAide();
  const [blocs, setBlocs] = useState<BlocsParLangue>(complement?.blocs ?? { "fr-CA": [{ type: "PARAGRAPHE", texte: "" }] });
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const cle = complement?.cle ?? valeurDuChamp(new FormData(evenement.currentTarget), "cle");
    const saisis = Object.entries(blocsDuFormulaire(evenement.currentTarget, blocs)).filter(([, liste]) => liste.length > 0);
    definition.mutate({ cle, blocs: Object.fromEntries(saisis) }, { onSuccess: onFermer });
  };
  const titre = complement === undefined ? t("aide.ui.tenant.nouveau")
    : t("aide.ui.tenant.modifier", { titre: t(`aide.${complement.cle}.titre`) });
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      {definition.isError && <AlerteErreur erreur={definition.error} />}
      <form onSubmit={soumettre} noValidate aria-label={t("aide.ui.tenant.modale")}
        onChange={(evenement) => { setBlocs(blocsDuFormulaire(evenement.currentTarget, blocs)); }}>
        {complement === undefined && (
          <ChampSelection libelle={t("aide.ui.tenant.choixEcran")} nom="cle" erreur={definition.error}
            options={cles.map((cle) => ({ valeur: cle, libelle: t(`aide.${cle}.titre`) }))} />
        )}
        {LANGUES_AIDE.map((langue) => (
          <EditeurBlocsAide key={`${langue}-${String((blocs[langue] ?? []).length)}`} langue={langue} blocs={blocs[langue] ?? []}
            erreur={definition.error} onChanger={(nouveaux) => { setBlocs({ ...blocs, [langue]: nouveaux }); }} />
        ))}
        <button type="submit" className="principal" disabled={definition.isPending}>{t("aide.ui.tenant.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
