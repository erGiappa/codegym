# Immagine della sandbox per l'esecuzione del codice degli esercizi.
# Java 21, utente non root, nessun file di configurazione o segreto.
FROM eclipse-temurin:21-jdk-alpine

RUN addgroup -g 10001 sandbox && adduser -D -u 10001 -G sandbox sandbox

WORKDIR /opt/sandbox
COPY SandboxRunner.java .
RUN javac -d /opt/sandbox/classes SandboxRunner.java && rm SandboxRunner.java

USER 10001:10001
ENTRYPOINT ["java", "-Xmx192m", "-XX:+UseSerialGC", "-XX:-UsePerfData", "-cp", "/opt/sandbox/classes", "SandboxRunner"]
