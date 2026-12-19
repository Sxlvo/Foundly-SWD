# Lab 7 · Sicurezza di Foundly

Abbiamo aggiunto tre controlli. CodeQL cerca problemi nel codice Java. Secret Scanning cerca credenziali pubblicate nel repository. Dependabot avvisa quando una dipendenza è coinvolta in una vulnerabilità nota e propone aggiornamenti.

## CodeQL

Il workflow [CodeQL](.github/workflows/codeql-analysis.yml) compila Foundly con Java 21 e analizza il codice sui push, sulle pull request e una volta alla settimana. Abbiamo scelto `security-and-quality` per trovare sia problemi di sicurezza sia difetti come risorse lasciate aperte. Gli avvisi vengono pubblicati nella scheda **Security → Code scanning**.

Nella [CI](.github/workflows/ci.yml) l’analisi parte dopo la build, i test, JaCoCo e PITest. Dopo aver caricato il report, la CI fallisce se l’analisi contiene risultati di gravità **High o Critical**. Il workflow Docker pubblica solo dopo una CI riuscita su `main`.

## Secret Scanning e Push Protection

Secret Scanning cerca segreti riconoscibili nei file e nella cronologia. Abbiamo attivato Push Protection per bloccare i push che contengono segreti supportati. Usiamo i rilevatori di GitHub, senza regole personalizzate.

Foundly legge le credenziali del database e della posta dall’ambiente. Docker Compose usa file locali esclusi da Git e i token della CI sono nei segreti di GitHub Actions. Se una credenziale viene pubblicata, la revochiamo sul servizio che l’ha emessa, la sostituiamo e aggiorniamo il segreto usato dal progetto.

## Dependabot

Abbiamo configurato [Dependabot](.github/dependabot.yml) per proporre aggiornamenti Maven ogni giorno e delle GitHub Actions ogni settimana. Le PR sono assegnate a `Sxlvo`. Le rivediamo singolarmente e controlliamo la CI prima di unirle.

Nella prima CI GitHub ha risposto **HTTP 403**. Il permesso per CodeQL non dava accesso agli avvisi Dependabot. Il workflow [Dependabot Alert Check](.github/workflows/dependabot-alerts.yml) usa il [permesso di sola lettura](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax#permissions) `vulnerability-alerts: read`. A ogni push su `main` o su avvio manuale controlla gli avvisi aperti e fallisce se ne trova anche uno o se la richiesta fallisce. È un controllo separato dalla CI. Sulle pull request **Dependency Review** blocca l’introduzione di nuove dipendenze con vulnerabilità High o Critical.

## Correzioni principali

Abbiamo aggiornato Connector/J, Jakarta Mail e JSON e rimosso la dipendenza Tomcat JDBC inutilizzata. Nel codice abbiamo limitato i tipi di immagine ammessi, attivato il controllo dell’identità del server SMTP, aggiunto timeout alle richieste di geocoding e limitato i tentativi sul codice di recupero password.

Nel controllo successivo abbiamo corretto anche la gestione dei reclami. Prima di accettare, rifiutare o confermare uno scambio, Foundly verifica che il reclamo appartenga alla segnalazione e che l’utente abbia il ruolo previsto. Per il ritiro al Drop-Point, il codice deve appartenere a quel punto di consegna e allo stesso reclamo. I test verificano che le richieste non autorizzate siano respinte senza aggiornare i dati.

## Risultati

| Controllo | Evidenza |
| --- | --- |
| Test e copertura dopo la correzione | 201 test passati in locale e soglie JaCoCo rispettate |
| Mutation testing dopo la correzione | 85% in locale, con 1.126 mutanti rilevati su 1.321 |
| [Code scanning](https://github.com/Sxlvo/Foundly-SWD/security/code-scanning) | 0 avvisi aperti su `main` per tutte le gravità |
| [Dependabot](https://github.com/Sxlvo/Foundly-SWD/security/dependabot) | 0 avvisi aperti per tutte le gravità. Le proposte di aggiornamento si vedono nelle PR |
| [Secret Scanning](https://github.com/Sxlvo/Foundly-SWD/security/secret-scanning) | 0 avvisi aperti su GitHub, Push Protection attiva |

Abbiamo ricontrollato le tre dashboard GitHub con `main` a `5c4c791`. Mancano avvisi chiusi con cui calcolare un tempo medio di risoluzione. Diamo precedenza ai casi High e Critical e valutiamo gli altri in base ai flussi coinvolti. [Prima run del Lab 7](https://github.com/Sxlvo/Foundly-SWD/actions/runs/47317844900) · [Analisi CodeQL](https://github.com/Sxlvo/Foundly-SWD/actions/runs/47317844960) · [Risultati dei servizi esterni](Security_and_Quality.md)
