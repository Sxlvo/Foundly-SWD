# Lab 1 · CI/CD

Abbiamo automatizzato la verifica di Foundly con GitHub Actions. A ogni push o pull request verso `main` o `master`, il workflow scarica il commit, configura Java 21 ed esegue `./mvnw clean verify`. Maven riparte da una build pulita, esegue i test e genera il WAR.

Il Maven Wrapper fissa Maven a **3.9.6**, così la build usa la stessa versione su GitHub e in locale. I test simulano le dipendenze esterne, quindi possono girare anche senza un database Aiven attivo. Con il Lab 4 abbiamo aggiunto alla pipeline le soglie di copertura e di mutation testing.

La CI invia i report dei test e della copertura a Codecov. SonarQube Cloud valuta le modifiche prima della pubblicazione. CodeQL controlla il codice Java, mentre GitGuardian e Snyk controllano i segreti e le dipendenze in un job separato. Solo dopo una CI riuscita su `main` il workflow Docker riprende il WAR della stessa esecuzione e pubblica l’immagine. I [controlli di GitHub](security.md) e i [servizi del Lab 8](Security_and_Quality.md) sono descritti nei rispettivi report.

## Problema incontrato

Al primo avvio Maven Central ha risposto con **HTTP 429** durante il download di Maven. Abbiamo rilanciato il workflow sullo stesso commit. Il download è riuscito, tutti i **177 test** sono passati e il WAR è stato generato. [Run riuscita del Lab 1](https://github.com/Sxlvo/Foundly-SWD/actions/runs/45854471636/job/140031308493)

## Riferimento del corso

Come nel workflow di riferimento, usiamo Java 21 per compilare ed eseguire i test. SorrentoMarina usa SQLite, mentre i test di Foundly simulano l’accesso al database. Il risultato dei 177 test riguarda Foundly. [Workflow di riferimento](https://github.com/dardin88/SorrentoMarina/blob/21b0e18f42da5ef2f9759a07f1d02f8a99970f3c/.github/workflows/build-test.yml)
