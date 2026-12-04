import { useRef, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useModifierBrouillon } from "../../application/cas-utilisation/useRecette";
import type { Recette, References, VersionRecette } from "../../domaine/modele/Recette";
import { erreursDeChamp } from "../../domaine/regle/erreursSaisie";
import {
  champsInitiaux, champsLus, lignesEtapes, lignesIngredients, lignesUstensiles, saisieIngredients, saisieUstensiles, type FabriqueCle,
} from "../../domaine/regle/lignesBrouillon";
import { AlerteEcriture } from "./AlerteEcriture";
import { ChampsCuisson, ChampsMaintien, ChampsPortions } from "./ChampsBrouillon";
import { ResumeErreurs } from "./ResumeErreurs";
import { SaisieEtapes } from "./SaisieEtapes";
import { SaisieIngredients } from "./SaisieIngredients";
import { SaisieUstensiles } from "./SaisieUstensiles";

interface Proprietes {
  readonly recette: Recette;
  readonly version: VersionRecette;
  readonly references: References;
}

/** Clés de ligne stables le temps de la saisie : un compteur propre au formulaire. */
function useFabriqueCle(): FabriqueCle {
  const compteur = useRef(0);
  return () => {
    compteur.current += 1;
    return `ligne-${String(compteur.current)}`;
  };
}

/** Refus de l'enregistrement : les erreurs de saisie en résumé, une édition concurrente ou tout autre refus par son alerte. */
function Refus({ erreur, onRechargee }: { readonly erreur: unknown; readonly onRechargee: () => void }) {
  return erreursDeChamp(erreur).length > 0 ? <ResumeErreurs erreur={erreur} /> : <AlerteEcriture erreur={erreur} onRechargee={onRechargee} />;
}

/**
 * Contenu du brouillon (CA-7 à CA-10) : prérempli depuis la version lue, remplacé d'un bloc sur la version d'agrégat lue
 * (`If-Match`). Toutes les erreurs sont résumées en tête et affichées près de leur champ ; la saisie n'est jamais perdue.
 */
export function FormulaireBrouillon({ recette, version, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const naviguer = useNavigate();
  const cle = useFabriqueCle();
  const [initiaux] = useState(() => champsInitiaux(version, i18n.language));
  const [ingredients, setIngredients] = useState(() => lignesIngredients(version, i18n.language, cle));
  const [etapes, setEtapes] = useState(() => lignesEtapes(version, cle));
  const [ustensiles, setUstensiles] = useState(() => lignesUstensiles(version, cle));
  const enregistrement = useModifierBrouillon(recette.id);
  const fiche = `/planification/recettes/${encodeURIComponent(recette.id)}?version=${String(version.numero)}`;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const saisie = { ...champsLus((nom) => valeurDuChamp(donnees, nom)), ingredients: saisieIngredients(ingredients),
      etapes: etapes.map((etape) => etape.texte), ustensiles: saisieUstensiles(ustensiles) };
    enregistrement.mutate({ version: recette.version, saisie }, { onSuccess: () => { void naviguer(fiche); } });
  };
  const erreur = enregistrement.error;
  return (
    <form onSubmit={soumettre} noValidate className="formulaire-brouillon">
      {enregistrement.isError && <Refus erreur={erreur} onRechargee={enregistrement.reset} />}
      <ChampsPortions initiaux={initiaux} references={references} erreur={erreur} />
      <SaisieIngredients lignes={ingredients} unites={references.unites} erreur={erreur} cle={cle} onChanger={setIngredients} />
      <SaisieEtapes lignes={etapes} erreur={erreur} cle={cle} onChanger={setEtapes} />
      <ChampsCuisson initiaux={initiaux} references={references} erreur={erreur} />
      <ChampsMaintien initiaux={initiaux} references={references} erreur={erreur} />
      <SaisieUstensiles lignes={ustensiles} ustensiles={references.ustensiles} erreur={erreur} cle={cle} onChanger={setUstensiles} />
      <div className="actions">
        <button type="submit" disabled={enregistrement.isPending}>{t("recette.brouillon.enregistrer")}</button>
      </div>
    </form>
  );
}
