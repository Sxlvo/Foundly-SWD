# Lab 1 · CI/CD

Abbiamo automatizzato la verifica di Foundly con GitHub Actions. A ogni push o pull request verso `main` o `master`, il workflow scarica il commit, configura Java 21 ed esegue `./mvnw clean verify`. Maven riparte da una build pulita, esegue i test e genera il WAR.

Il Maven Wrapper fissa Maven a **3.9.6**, così la build usa la stessa versione su GitHub e in locale. I test simulano le dipendenze esterne, quindi possono girare anche senza un database Aiven attivo. Con il Lab 4 abbiamo aggiunto alla pipeline le soglie di copertura e di mutation testing.

La CI invia i report dei test e della copertura a Codecov. SonarQube Cloud valuta le modifiche prima della pubblicazione. CodeQL controlla il codice Java, mentre GitGuardian e Snyk controllano i segreti e le dipendenze in un job separato. Solo dopo una CI riuscita su `main` il workflow Docker riprende il WAR della stessa esecuzione e pubblica l’immagine. I [controlli di GitHub](security.md) e i [servizi del Lab 8](Security_and_Quality.md) sono descritti nei rispettivi report.

## Problema incontrato

Al primo avvio Maven Central ha risposto con **HTTP 429** durante il download di Maven. Abbiamo rilanciato il workflow sullo stesso commit. Il download è riuscito, tutti i **177 test** sono passati e il WAR è stato generato. [Run riuscita del Lab 1](https://github.com/Sxlvo/Foundly-SWD/actions/runs/45854471636/job/140031308493)

In seguito Maven non ha trovato il plugin Surefire 3.7.0. Abbiamo ripristinato la versione 3.5.4. La CI riprova il download una volta solo se Maven segnala un errore di risoluzione dei plugin. Se falliscono i test o le soglie di copertura, la build si ferma. La [verifica di 267a39d](https://github.com/Sxlvo/Foundly-SWD/actions/runs/50650439559) è riuscita con la suite ampliata a 202 test.

## Verifica su SorrentoMarina

Abbiamo esaminato il [workflow del docente](https://github.com/dardin88/SorrentoMarina/blob/82bc1a5f797455d8bbafe091c8590a2779bce5f3/.github/workflows/build-test.yml) al commit `82bc1a5`. Parte sui push e sulle pull request verso `main`. Configura Java 25, recupera le dipendenze Maven dalla cache e prepara SQLite da `schema.sql`. Dopo i test genera i report e prepara il WAR. Il passaggio PITest consente di proseguire anche in caso di errore. Su Foundly abbiamo scelto di bloccare la pubblicazione se il mutation score scende sotto la soglia.

Abbiamo riprodotto in locale la parte di build del workflow in un container Maven con Temurin 25. Abbiamo creato il database con lo schema del progetto, verificato i 4 record di `LIDO` e montato il file in `/tmp/sorrentodb.sqlite`. Con `DB_TYPE=sqlite` e `SQLITE_DB_PATH` impostato su quel percorso, `mvn clean test jacoco:report package` ha generato il report e il WAR.

Su **445 test rilevati, 444 sono passati e uno era disabilitato** con `@Disabled` in `FrontControllerTest`. Nessun errore o fallimento. Abbiamo usato il WAR per le [prove Docker](Docker.md). La pubblicazione dei report sull’account del docente resta fuori dalla prova locale.
