import { useState } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { TYPES_CHAMP, type CatalogueTenant, type Champ, type ChampSaisi } from "../../domaine/modele/Formulaire";

interface Proprietes {
  readonly erreur: unknown;
  readonly catalogues: readonly CatalogueTenant[];
  readonly initiaux: readonly Champ[];
}

/** Champs saisis d'un formulaire soumis : un groupe « champs[i].… » par champ, dans l'ordre affiché. */
export function champsSaisis(donnees: FormData, nombre: number): ChampSaisi[] {
  return Array.from({ length: nombre }, (_v, rang) => {
    const lire = (nom: string) => valeurDuChamp(donnees, `champs[${String(rang)}].${nom}`);
    return { code: lire("code"), libelle: lire("libelles"), type: lire("type"), estObligatoire: lire("estObligatoire") === "on",
      longueurMaximale: lire("longueurMaximale"), minimum: lire("minimum"), maximum: lire("maximum"), catalogueId: lire("catalogue") };
  });
}

function texte(valeur: number | string | null | undefined): string {
  return valeur === null || valeur === undefined ? "" : String(valeur);
}

interface ProprietesLigne {
  readonly rang: number;
  readonly initial: Champ | undefined;
  readonly erreur: unknown;
  readonly catalogues: readonly CatalogueTenant[];
  readonly estSeul: boolean;
  readonly onRetirer: () => void;
}

/** Un champ de l'éditeur : un groupe « champs[rang].… » prérempli de la version précédente. */
function LigneChamp({ rang, initial, erreur, catalogues, estSeul, onRetirer }: ProprietesLigne) {
  const { t } = useTranslation();
  const nom = (suffixe: string) => `champs[${String(rang)}].${suffixe}`;
  const champ: Champ = initial ?? { code: "", libelles: {}, type: "", estObligatoire: false };
  return (
    <fieldset className="champ-formulaire">
      <legend>{t("configuration.formulaire.champ", { rang: rang + 1 })}</legend>
      <ChampFormulaire libelle={t("configuration.formulaire.codeChamp")} nom={nom("code")} erreur={erreur} valeurInitiale={champ.code} />
      <ChampFormulaire libelle={t("configuration.formulaire.libelleChamp")} nom={nom("libelles")} erreur={erreur}
        valeurInitiale={champ.libelles["fr-CA"] ?? ""} />
      <ChampSelection libelle={t("configuration.formulaire.type")} nom={nom("type")} erreur={erreur} optionVide={t("configuration.formulaire.choisir")}
        options={TYPES_CHAMP.map((type) => ({ valeur: type, libelle: t(`configuration.formulaire.types.${type}`) }))} valeurInitiale={champ.type} />
      <label className="case"><input type="checkbox" name={nom("estObligatoire")} defaultChecked={champ.estObligatoire} />
        {t("configuration.formulaire.obligatoire")}</label>
      <ChampFormulaire libelle={t("configuration.formulaire.longueur")} nom={nom("longueurMaximale")} erreur={erreur}
        valeurInitiale={texte(champ.longueurMaximale)} />
      <ChampFormulaire libelle={t("configuration.formulaire.minimum")} nom={nom("minimum")} erreur={erreur} valeurInitiale={texte(champ.minimum)} />
      <ChampFormulaire libelle={t("configuration.formulaire.maximum")} nom={nom("maximum")} erreur={erreur} valeurInitiale={texte(champ.maximum)} />
      <ChampSelection libelle={t("configuration.formulaire.catalogue")} nom={nom("catalogue")} erreur={erreur}
        optionVide={t("configuration.formulaire.aucunCatalogue")} options={catalogues.map((catalogue) => ({ valeur: catalogue.id, libelle: catalogue.code }))}
        valeurInitiale={texte(champ.catalogueId)} />
      <button type="button" disabled={estSeul} onClick={onRetirer}>{t("configuration.formulaire.retirerChamp", { rang: rang + 1 })}</button>
    </fieldset>
  );
}

/** Éditeur des champs d'une version (MT-06 b, UI-28) : ajouter, retirer ; erreurs de l'API affichées sur chaque champ. */
export function EditeurChamps({ erreur, catalogues, initiaux }: Proprietes) {
  const { t } = useTranslation();
  const [cles, setCles] = useState<number[]>(initiaux.length === 0 ? [0] : initiaux.map((_c, rang) => rang));
  return (
    <>
      <input type="hidden" name="nombreChamps" value={cles.length} />
      {cles.map((cle, rang) => (
        <LigneChamp key={cle} rang={rang} initial={initiaux[cle]} erreur={erreur} catalogues={catalogues} estSeul={cles.length === 1}
          onRetirer={() => { setCles(cles.filter((autre) => autre !== cle)); }} />
      ))}
      <button type="button" onClick={() => { setCles([...cles, Math.max(...cles, initiaux.length) + 1]); }}>{t("configuration.formulaire.ajouterChamp")}</button>
    </>
  );
}
