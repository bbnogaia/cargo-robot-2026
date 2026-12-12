## ----------------------------------------------------------
## Dockerfile per il contesto qak ctxcargocompany (cargocompany3)
## ----------------------------------------------------------
## Prima:   gradlew distTar     (crea build/distributions/cargocompany3-1.0.tar)
## Poi:     docker build -t cargocompany3:1.0 .
## (oppure, dalla cartella Sprint3: ./build-images.sh)

FROM eclipse-temurin:17.0.5_8-jre-focal

## ADD estrae il tar
ADD ./build/distributions/cargocompany3-1.0.tar /
WORKDIR /cargocompany3-1.0/bin

## Il main carica cargocompany3.pl e sysRules.pl dalla cartella corrente
COPY ./cargocompany3.pl ./sysRules.pl ./Californium3.properties ./

## Il .pl generato dal .qak usa localhost/127.0.0.1: dentro Docker gli altri
## servizi si raggiungono col nome del servizio del docker-compose.
## Il build fallisce se la sostituzione non avviene (es. .pl cambiato).
RUN sed -i \
      -e 's/^mqttBroker("localhost"/mqttBroker("mosquitto"/' \
      -e 's/context(ctxrobotsmart, *"127\.0\.0\.1"/context(ctxrobotsmart, "robotsmart26"/' \
      cargocompany3.pl \
 && grep -q 'mqttBroker("mosquitto"' cargocompany3.pl \
 && grep -q 'context(ctxrobotsmart, "robotsmart26"' cargocompany3.pl

## 8040/tcp: messaggi qak   8040/udp: CoAP (osservazione di webgui)
EXPOSE 8040/tcp 8040/udp

CMD ["bash", "cargocompany3"]
