# Lab 4 · Mutation testing con PITest

JaCoCo ci dice quali istruzioni vengono eseguite dai test. Con PITest abbiamo anche verificato se i test si accorgono di piccoli cambiamenti nel codice, come una condizione invertita o un’assegnazione rimossa.

Per le misure del Lab 4 abbiamo usato **PITest 1.30.2** con il plugin JUnit 5 **1.2.3**, indicando le classi e i test dei package `controller.*` e `model.*`. La CI genera report HTML e XML e richiede almeno **80% di mutation score** e **80% di copertura delle righe**.

Il [POM](pom.xml) è poi passato a PITest 1.31.0. La tabella conserva le misure del Lab 4 per confrontare i test prima e dopo le modifiche a parità di versione.

## Cosa abbiamo migliorato

| Prova | Mutanti rilevati dai test | Sopravvissuti | Senza copertura | Mutation score |
| --- | ---: | ---: | ---: | ---: |
| Iniziale | 609 su 1.256 | 400 | 247 | 48% |
| Finale | 1.070 su 1.258 | 172 | 16 | 85% |

Molti test controllavano solo che il metodo restituisse successo. Per questo alcune modifiche ai dati passati al DAO sopravvivevano. Abbiamo iniziato a verificare anche **quali dati venivano salvati**, per esempio il ruolo e il punteggio iniziale. Abbiamo aggiunto prove sui valori di confine, come i **100 e 150 punti** che cambiano il badge. Tra i miglioramenti più chiari c’è il servizio dei Drop-Point, passato dal **25,9% al 94,8%**.

## Problemi incontrati

PITest leggeva da Surefire un parametro che esiste solo quando JaCoCo prepara la build. Abbiamo separato le configurazioni per poter avviare PITest anche da solo. Il servizio email usava inoltre un thread separato, che sfuggiva al mock. Nei test eseguiamo l’invio in modo sincrono, così la simulazione funziona senza collegarsi al server di posta.

Alcuni mutanti rimasti riguardano soprattutto i messaggi di log, altri i limiti di lunghezza dei campi nelle segnalazioni e nel recupero password. Partiremmo da questi ultimi, perché possono cambiare quali richieste vengono accettate. [Risultato in GitHub Actions](https://github.com/Sxlvo/Foundly-SWD/actions/runs/47144653309)
