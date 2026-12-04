import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useDenree, useReferences } from "../../application/cas-utilisation/useCatalogue";
import type { Article, Denree, References } from "../../domaine/modele/Denree";
import { CartesFiche } from "../composant/CartesFiche";
import { OngletsDenree, type CommandesOnglets } from "../composant/OngletsDenree";
import { ModaleConversions } from "../modale/ModaleConversions";
import { ModaleModificationDenree } from "../modale/ModaleModificationDenree";
import { ModaleNouvelArticle } from "../modale/ModaleNouvelArticle";
import { ModaleRetrait } from "../modale/ModaleRetrait";
import { ModaleValeursNutritives } from "../modale/ModaleValeursNutritives";

type Modale =
  | { readonly nature: "modification" | "retrait" | "nutrition" | "conversions" | "article" }
  | { readonly nature: "retraitArticle"; readonly article: Article };

interface ProprietesModale {
  readonly modale: Modale;
  readonly denree: Denree;
  readonly references: References;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. Elle lit la fiche courante, donc la dernière version lue. */
function ModaleCourante({ modale, ...proprietes }: ProprietesModale) {
  switch (modale.nature) {
    case "modification":
      return <ModaleModificationDenree {...proprietes} />;
    case "retrait":
      return <ModaleRetrait denree={proprietes.denree} onFermer={proprietes.onFermer} />;
    case "nutrition":
      return <ModaleValeursNutritives {...proprietes} />;
    case "conversions":
      return <ModaleConversions {...proprietes} />;
    case "article":
      return <ModaleNouvelArticle {...proprietes} />;
    case "retraitArticle":
      return <ModaleRetrait denree={proprietes.denree} article={modale.article} onFermer={proprietes.onFermer} />;
  }
}

interface ProprietesFiche {
  readonly denree: Denree;
  readonly references: References;
  readonly peutEcrire: boolean;
}

/** Fiche chargée : en-tête, commandes (permission d'écriture, denrée active), onglets et cartes. */
function Fiche({ denree, references, peutEcrire }: ProprietesFiche) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  const ecriture = peutEcrire && denree.estActive;
  const commandes: CommandesOnglets | null = ecriture ? { onNutrition: () => setModale({ nature: "nutrition" }),
    onConversions: () => setModale({ nature: "conversions" }), onArticle: () => setModale({ nature: "article" }),
    onRetirerArticle: (article) => setModale({ nature: "retraitArticle", article }) } : null;
  return (
    <main>
      <h1>{denree.nom}</h1>
      <p>{t("catalogue.fiche.sousTitre", { code: denree.code, etat: t(denree.estActive ? "catalogue.etat.active" : "catalogue.etat.retiree") })}</p>
      {ecriture && (
        <div className="actions">
          <button type="button" onClick={() => setModale({ nature: "modification" })}>{t("catalogue.modification.bouton")}</button>
          <button type="button" className="destructeur" onClick={() => setModale({ nature: "retrait" })}>{t("catalogue.retrait.bouton")}</button>
        </div>
      )}
      <OngletsDenree denree={denree} references={references} commandes={commandes} />
      <CartesFiche denree={denree} references={references} />
      {modale !== null && <ModaleCourante modale={modale} denree={denree} references={references} onFermer={() => setModale(null)} />}
    </main>
  );
}

interface Proprietes {
  /** `catalogue.ecrire` : commandes d'écriture proposées (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

/** Fiche d'une denrée (VF-02, EF-29, EF-30) : général, valeurs nutritives, articles des fournisseurs, conversions d'unités. */
export function PageFicheDenree({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const denree = useDenree(String(useParams()["id"]));
  const references = useReferences();
  if (denree.isSuccess && references.isSuccess) return <Fiche denree={denree.data} references={references.data} peutEcrire={peutEcrire} />;
  const echec = [denree.error, references.error].find((erreur) => erreur !== null);
  if (echec === undefined) return <main><p role="status">{t("commun.chargement")}</p></main>;
  return (
    <main>
      <h1>{t("catalogue.fiche.titre")}</h1>
      <AlerteErreur erreur={echec} />
      <Link to="/approvisionnement/catalogue">{t("catalogue.fiche.retour")}</Link>
    </main>
  );
}
