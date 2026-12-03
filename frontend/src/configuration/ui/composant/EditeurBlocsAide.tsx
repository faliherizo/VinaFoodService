import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { BlocAide } from "../../domaine/modele/Aide";

interface Proprietes {
  readonly langue: string;
  readonly blocs: readonly BlocAide[];
  readonly erreur: unknown;
  /** Blocs à jour de la saisie (le formulaire les relit à chaque frappe) : un ajout ou un retrait ne perd rien. */
  readonly onChanger: (blocs: readonly BlocAide[]) => void;
}

/** Nom d'un champ tel que l'API désigne ses erreurs : « blocs.fr-CA[0].texte ». */
export const nomChamp = (langue: string, rang: number, champ: string) => `blocs.${langue}[${String(rang)}].${champ}`;

/** Blocs d'une langue lus dans le formulaire (types connus de l'éditeur, valeurs saisies). */
export function blocsSaisis(donnees: FormData, langue: string, types: readonly BlocAide[]): readonly BlocAide[] {
  return types.map((bloc, rang): BlocAide => (bloc.type === "PARAGRAPHE"
    ? { type: "PARAGRAPHE", texte: valeurDuChamp(donnees, nomChamp(langue, rang, "texte")) }
    : { type: "LIEN", libelle: valeurDuChamp(donnees, nomChamp(langue, rang, "libelle")),
      adresse: valeurDuChamp(donnees, nomChamp(langue, rang, "adresse")) }));
}

/** Un bloc : paragraphe (texte) ou lien (libellé, adresse), avec son bouton de retrait. */
function ChampsBloc({ langue, bloc, rang, erreur, onRetirer }: { readonly langue: string; readonly bloc: BlocAide; readonly rang: number;
  readonly erreur: unknown; readonly onRetirer: () => void }) {
  const { t } = useTranslation();
  const numero = rang + 1;
  return (
    <div className="bloc-aide">
      {bloc.type === "PARAGRAPHE"
        ? <ChampFormulaire libelle={t("aide.ui.tenant.texte", { numero })} nom={nomChamp(langue, rang, "texte")} erreur={erreur}
          valeurInitiale={bloc.texte} />
        : (
          <>
            <ChampFormulaire libelle={t("aide.ui.tenant.libelle", { numero })} nom={nomChamp(langue, rang, "libelle")} erreur={erreur}
              valeurInitiale={bloc.libelle} />
            <ChampFormulaire libelle={t("aide.ui.tenant.adresse", { numero })} nom={nomChamp(langue, rang, "adresse")} erreur={erreur}
              valeurInitiale={bloc.adresse} aide={t("aide.ui.tenant.aideAdresse")} />
          </>
        )}
      <button type="button" onClick={onRetirer}>{t("aide.ui.tenant.retirerBloc", { numero })}</button>
    </div>
  );
}

/** Blocs d'une langue (MT-11, règle 4) : ajout d'un paragraphe ou d'un lien, retrait d'un bloc ; rien de saisi n'est perdu. */
export function EditeurBlocsAide({ langue, blocs, erreur, onChanger }: Proprietes) {
  const { t } = useTranslation();
  return (
    <fieldset>
      <legend>{t(`aide.ui.tenant.langue.${langue}`)}</legend>
      {blocs.map((bloc, rang) => (
        <ChampsBloc key={`${bloc.type}-${String(rang)}`} langue={langue} bloc={bloc} rang={rang} erreur={erreur}
          onRetirer={() => { onChanger(blocs.filter((_bloc, indice) => indice !== rang)); }} />
      ))}
      <div className="actions">
        <button type="button" onClick={() => { onChanger([...blocs, { type: "PARAGRAPHE", texte: "" }]); }}>
          {t("aide.ui.tenant.ajouterParagraphe")}
        </button>
        <button type="button" onClick={() => { onChanger([...blocs, { type: "LIEN", libelle: "", adresse: "" }]); }}>
          {t("aide.ui.tenant.ajouterLien")}
        </button>
      </div>
    </fieldset>
  );
}
