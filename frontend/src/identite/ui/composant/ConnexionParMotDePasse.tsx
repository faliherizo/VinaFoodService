import { useState } from "react";
import { useTranslation } from "react-i18next";
import type { DefiSecondFacteur, ModeConnexion } from "../../domaine/modele/SecondFacteur";
import { EtapeSecondFacteur } from "./EtapeSecondFacteur";
import { FormulaireMotDePasse } from "./FormulaireMotDePasse";

interface Proprietes {
  /** Code de l'organisation du lien direct (`?organisation=`), proposé d'office. */
  readonly organisation: string | null;
  readonly retour: string;
}

/** Défi en cours : il ne vit que dans l'état de l'écran, avec l'organisation saisie (ASVS V3.2). */
interface DefiEnCours {
  readonly organisation: string;
  readonly defi: DefiSecondFacteur;
}

/**
 * Connexion par identifiant et mot de passe (VM-02, VM-06) : compte local ou compte de l'établissement (Active Directory), selon les
 * modes de l'organisation ; hors des plages internes, le second facteur suit le mot de passe, dans la même section. Au retour vers
 * le mot de passe, l'organisation et le mode déjà choisis sont repris : rien n'est à ressaisir (WCAG 3.3.7).
 */
export function ConnexionParMotDePasse({ organisation, retour }: Proprietes) {
  const { t } = useTranslation();
  const [defi, setDefi] = useState<DefiEnCours | null>(null);
  const [estDefiExpire, setEstDefiExpire] = useState(false);
  const [organisationConnue, setOrganisationConnue] = useState(organisation);
  const [choix, setChoix] = useState<ModeConnexion | null>(null);
  const exiger = (code: string, emis: DefiSecondFacteur) => {
    setEstDefiExpire(false);
    setOrganisationConnue(code);
    setDefi({ organisation: code, defi: emis });
  };
  return (
    <section aria-labelledby="titre-connexion-locale">
      {defi === null
        ? <FormulaireMotDePasse organisation={organisationConnue} retour={retour} estDefiExpire={estDefiExpire} choix={choix}
          onChoisir={setChoix} onDefi={exiger} />
        : (
          <>
            <h2 id="titre-connexion-locale">{t("connexion.secondFacteur.section")}</h2>
            <EtapeSecondFacteur organisation={defi.organisation} defi={defi.defi} retour={retour}
              onRecommencer={(estDefiInvalide) => { setEstDefiExpire(estDefiInvalide); setDefi(null); }} />
          </>
        )}
    </section>
  );
}
