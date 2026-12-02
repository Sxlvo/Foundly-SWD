# Lab 5 · Verifica con JML

## Cosa abbiamo verificato e perché

Abbiamo scelto il punteggio dell’utente e l’assegnazione del badge. Sono regole visibili nella classifica e un errore al valore esatto di una soglia può assegnare il badge sbagliato. Possiamo verificare queste regole in isolamento, senza avviare Tomcat o MySQL.

In `Utente` l’invariante richiede un punteggio sempre maggiore o uguale a zero. Il setter richiede un valore non negativo, modifica solo il punteggio e garantisce che il valore salvato coincida con quello ricevuto. Il getter restituisce quel valore e non modifica lo stato. I campi facoltativi possono essere nulli, come nel modello già usato da Foundly.

Il contratto del badge prevede `OCCHIO_DI_FALCO` sotto 100 punti, `DETECTIVE` da 100 a 149 e `SHERLOCK_HOLMES` da 150 in su. La scelta del badge non modifica lo stato.

## Esiti e problemi incontrati

**ESC, controllo senza eseguire il codice.** OpenJML ha verificato le due classi senza errori o avvisi, controllando in tutto 27 metodi e costruttori. Per vedere se ESC rilevava un errore, in una copia abbiamo cambiato `>= 150` in `> 150` lasciando il contratto corretto. A 150 punti il codice modificato avrebbe dato `DETECTIVE` al posto di `SHERLOCK_HOLMES`, ed ESC ha segnalato proprio quella violazione.

**Problema con OpenJML.** Alla prima prova RAC, OpenJML si fermava con un errore interno mentre preparava l’intero servizio. Abbiamo separato il calcolo del badge in una classe più piccola, che Foundly usa nel flusso reale. Così abbiamo potuto eseguire RAC sulla regola del badge e sul modello utente.

**RAC, controllo durante l’esecuzione.** Abbiamo provato 0, 99, 100, 149 e 150 punti. Il badge cambia nei punti attesi, a 100 e a 150. Poi abbiamo provato a salvare `-1` nel modello. Con i controlli RAC attivi, il valore è stato rifiutato e il punteggio è rimasto a 150.

La prova sulla soglia ci ha mostrato che il contratto va scritto a partire dalla regola dell’app. Se contratto e codice condividono lo stesso errore, ESC può comunque trovarli coerenti. Abbiamo verificato il calcolo e il punteggio in memoria. La chiamata al DAO è controllata a parte con Mockito. Maven ha confermato **195 test passati** e le soglie JaCoCo rispettate.

## Come ripetere la verifica

Dalla radice del progetto, con Java 21 attivo, imposta `OPENJML_HOME` alla cartella in cui hai estratto [OpenJML 21.0.29](https://github.com/OpenJML/OpenJML/releases/tag/21.0.29). Su macOS si può usare `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` per selezionare Java 21. I comandi usano `target/classes` come classpath e tengono le classi RAC in `target/rac`.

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
