## ----------------------------------------------------------
## Dockerfile per il server web (JavalinServer + index.html)
## ----------------------------------------------------------
## Prima:   gradlew distTar     (crea build/distributions/cc_webserver-1.0-SNAPSHOT.tar)
## Poi:     docker build -t cc_webserver:1.0 .
## (oppure, dalla cartella Sprint3: ./build-images.sh)

FROM eclipse-temurin:17.0.5_8-jre-focal

ADD ./build/distributions/cc_webserver-1.0-SNAPSHOT.tar /
WORKDIR /cc_webserver-1.0-SNAPSHOT

## JavalinServer serve la pagina da "resources/" relativo alla cartella corrente
COPY ./resources ./resources
COPY ./Californium.properties ./

## Gli indirizzi del contesto qak arrivano dal docker-compose (CTX_HOST, COAP_HOST)
EXPOSE 8081

CMD ["bash", "bin/cc_webserver"]
