# Lab 5 · Verifica con JML

Abbiamo scelto il punteggio e i badge perché un errore a **100 o 150 punti** può assegnare il badge sbagliato in classifica. Con JML abbiamo scritto le regole accanto al codice e le abbiamo controllate con **OpenJML 21.0.29**.

## Regole scritte

- **Invariante.** Il punteggio di un utente è sempre almeno zero.
- **Precondizione e postcondizione.** Per impostare il punteggio si deve passare un valore non negativo. Dopo la chiamata il punteggio memorizzato deve coincidere con il valore passato. La chiamata modifica solo quel campo.
- **Lettura del punteggio.** Il metodo restituisce il valore memorizzato senza modificare lo stato.
- **Badge.** Sotto 100 punti si ottiene `OCCHIO_DI_FALCO`, da 100 a 149 `DETECTIVE` e da 150 in su `SHERLOCK_HOLMES`. Il calcolo del badge legge il punteggio senza modificare lo stato.

## Risultati e difficoltà

**ESC** controlla le regole senza eseguire il codice. Ha verificato **27 metodi e costruttori in due classi**. In una copia abbiamo cambiato la condizione `>= 150` in `> 150` per simulare un errore. OpenJML ha segnalato che a 150 punti il codice avrebbe assegnato il badge sbagliato.

**RAC** controlla le regole mentre il codice gira. La prima prova si fermava con un errore interno di OpenJML quando compilavamo tutto il servizio. Abbiamo quindi spostato il calcolo del badge in una classe più piccola, usata anche da Foundly. I controlli sono riusciti per **0, 99, 100, 149 e 150 punti**. Il tentativo di impostare `-1` ha violato la precondizione e il punteggio è rimasto a 150.

La prova sulle soglie ci ha mostrato perché conviene scrivere il contratto a partire dalla regola dell’app. Se il contratto copia la stessa condizione sbagliata del codice, la verifica può confermare che sono coerenti. La verifica riguarda il punteggio e il calcolo del badge in memoria. I test Maven verificano a parte la chiamata al DAO.

## Come ripetere la verifica

Usa Java 21 e imposta `OPENJML_HOME` sulla cartella in cui hai estratto OpenJML. Esegui i comandi dalla radice di Foundly. [OpenJML 21.0.29](https://github.com/OpenJML/OpenJML/releases/tag/21.0.29)

```bash
export PATH="$OPENJML_HOME:$PATH"
openjml --version
./mvnw clean verify

utente=src/main/java/model/bean/Utente.java
badge=src/main/java/model/service/BadgePerPunteggio.java

openjml --esc --progress --class-path target/classes "$utente" "$badge"

mkdir -p target/rac
openjml --rac --class-path target/classes -d target/rac "$utente" "$badge"
rac_classpath="target/rac:target/classes:${OPENJML_HOME}/jmlruntime.jar"
"$JAVA_HOME/bin/javac" -cp "$rac_classpath" -d target/rac scripts/jml/VerificaPunteggio.java
"$JAVA_HOME/bin/java" -ea -Dorg.jmlspecs.openjml.rac=exception \
  -cp "$rac_classpath" model.service.VerificaPunteggio
```
