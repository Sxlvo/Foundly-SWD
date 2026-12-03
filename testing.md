# Lab 3 · Unit testing

Partivamo da **177 test**. Abbiamo rivisto la suite e trovato quattro controller senza test dedicati, tra cui la registrazione degli utenti. Abbiamo iniziato da lì perché un errore in quel passaggio può impedire l’accesso a Foundly o lasciare l’utente senza una risposta chiara.

## Cosa abbiamo testato

Abbiamo aggiunto **9 test** per la registrazione con **JUnit 6.1.3** e **Mockito 5.24.0**. Coprono l’apertura del form, la registrazione riuscita, l’account duplicato, il database indisponibile e cinque casi di dati non validi. Quando l’input è errato, controlliamo anche che la servlet si fermi prima di chiamare il servizio.

## Problemi incontrati

La servlet creava il servizio al suo interno, quindi era difficile simulare il risultato della registrazione. Abbiamo aggiunto un costruttore che ci permette di passare un servizio finto nei test. Quando abbiamo simulato il guasto del database, il codice provava a scrivere nel log della servlet. Fuori da Tomcat mancava la configurazione del log, quindi abbiamo inizializzato la servlet con una configurazione simulata.

Alla fine del Lab 3, `./mvnw clean verify` ha eseguito **186 test senza fallimenti** e ha prodotto il WAR. I casi rimasti aperti, come gli esiti del recupero password e alcune servlet senza test dedicati, hanno guidato il lavoro sulla copertura del Lab 4.
