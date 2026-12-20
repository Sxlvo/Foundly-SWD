<div align="center">
  <img src="src/main/webapp/assets/images/logo.png" alt="Logo di Foundly" width="160" height="160" />
  <h1>Foundly</h1>
</div>

[![Foundly CI](https://github.com/Sxlvo/Foundly-SWD/actions/workflows/ci.yml/badge.svg)](https://github.com/Sxlvo/Foundly-SWD/actions/workflows/ci.yml)
[![CodeQL](https://github.com/Sxlvo/Foundly-SWD/actions/workflows/codeql-analysis.yml/badge.svg)](https://github.com/Sxlvo/Foundly-SWD/actions/workflows/codeql-analysis.yml)
[![Code Coverage](https://codecov.io/gh/Sxlvo/Foundly-SWD/branch/main/graph/badge.svg)](https://codecov.io/gh/Sxlvo/Foundly-SWD)
[![Mutation Score 85%](https://img.shields.io/badge/Mutation%20Score-85%25-brightgreen)](mutation.md)

Foundly è un’applicazione web per segnalare, cercare e restituire oggetti smarriti. Chi trova un oggetto può fare delle domande per verificare che chi lo reclama sia il proprietario. I **Drop-Point** sono attività locali che possono custodire gli oggetti fino alla consegna. L’app gestisce anche segnalazioni di animali smarriti e assegna punti e badge per le restituzioni.

Il progetto usa Java 21, Jakarta Servlet 6.1, JSP, Tomcat 11 e MySQL. Maven compila l’app e produce il WAR. Il codice segue il modello MVC, con servizi per le regole dell’app e DAO per l’accesso al database.

## Avvio locale con Docker

Per provare Foundly basta Docker Desktop con Compose. Il database di prova resta sul computer ed è separato da Aiven. Dalla radice del progetto, su macOS o Linux con OpenSSL, crea le due password locali al primo avvio. Il blocco conserva i file già presenti.

```bash
(
  set -eu
  umask 077
  mkdir -p .local-secrets
  for file in .local-secrets/db-password .local-secrets/db-root-password; do
    if [ ! -e "$file" ]; then
      openssl rand -hex 24 > "$file"
    fi
    test -s "$file"
  done
)
docker compose up -d --build
docker compose ps
```

Quando `db` e `web` risultano `healthy`, apri [Foundly locale](http://127.0.0.1:18083/Foundly/index). MySQL importa lo schema al primo avvio del volume. Conserva i due file fuori da Git. Se il volume esiste già, servono le password usate per inizializzarlo.

Per leggere i log usa `docker compose logs --tail=50 db web`. Per fermare e rimuovere i container usa `docker compose down`. Il volume conserva i dati. L’opzione `-v` lo eliminerebbe.

## Avvio con Aiven

Servono Java 21, Tomcat 11, OpenSSL e il client MySQL. Imposta `JAVA_HOME` e `CATALINA_HOME` ed esegui i comandi dalla cartella del progetto.

1. Inizializza il database con `bash scripts/avvia-aiven.sh --init-db`. Lo script chiede la password di `avnadmin`, crea il database `foundly` se manca e importa lo schema preservando le righe esistenti.
2. Nella console di Aiven, verifica che `foundlyapp` abbia i permessi `SELECT`, `INSERT`, `UPDATE` e `DELETE` sul database.
3. Compila il WAR con `./mvnw package -DskipTests`. Poi esegui `bash scripts/avvia-aiven.sh` e inserisci la password di `foundlyapp`. Lo script verifica il certificato del server con `db/aiven-ca.pem`.
4. Apri [Foundly](http://127.0.0.1:18081/Foundly/index). Per fermare Tomcat premi **Ctrl+C** nel terminale.

Per usare un altro servizio Aiven, passa allo script host, porta e file CA, dopo il nome dello script o dopo `--init-db`. Il [Lab 2a](Docker.md) descrive anche l’ambiente locale con Docker Compose.

## Test

Usiamo JUnit e Mockito per verificare i flussi più importanti, come registrazione, login e recupero password. Copriamo sia i casi validi sia gli errori, per esempio un account già esistente o un database non disponibile. Simuliamo le dipendenze esterne per eseguire i test in locale e in CI senza avviare Tomcat o MySQL. Il comando `./mvnw clean verify` esegue la suite e controlla le soglie di copertura.

## Laboratori di Software Dependability

- [Lab 1 · CI/CD](CICD.md)
- [Lab 2a · Docker](Docker.md)
- [Lab 2b · Kubernetes con Minikube](https://github.com/Sxlvo/Foundly-SWD/issues/3)
- [Lab 3 · Unit testing](testing.md)
- Lab 4 · [Code coverage](coverage.md) e [Mutation testing](mutation.md)
- [Lab 5 · Verifica con JML](verification.md)
- [Lab 6 · Microbenchmark con JMH](benchmarking.md)
- [Lab 7 · Analisi di sicurezza in GitHub](security.md)
- [Lab 8 · GitGuardian, Snyk e SonarQube Cloud](Security_and_Quality.md)

## Autori

Foundly è stato sviluppato dal gruppo **NC05** per il corso di laurea triennale in Informatica dell’Università di Salerno.

- [Salvador Davide Passarelli](mailto:s.passarelli2@studenti.unisa.it)
- [Natale Nappi](mailto:n.nappi8@studenti.unisa.it)
- [Salvatore Lepore](mailto:s.lepore11@studenti.unisa.it)

Docente di riferimento **Prof. Carmine Gravino**.
