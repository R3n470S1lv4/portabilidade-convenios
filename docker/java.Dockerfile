# Serve aos dois módulos Java; MODULO é "backend" ou "central-simulada".
FROM maven:3.9-eclipse-temurin-17 AS compilacao
ARG MODULO
WORKDIR /projeto
COPY pom.xml ./
COPY backend/pom.xml backend/
COPY backend/src backend/src
COPY central-simulada/pom.xml central-simulada/
COPY central-simulada/src central-simulada/src
RUN mvn -B -ntp -pl ${MODULO} -am package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre
ARG MODULO
# O volume nomeado herda o dono de /dados; sem isso, o H2 não conseguiria gravar nele.
RUN useradd --system --no-create-home aplicacao \
    && mkdir /dados \
    && chown aplicacao:aplicacao /dados
WORKDIR /app
COPY --from=compilacao /projeto/${MODULO}/target/*.jar aplicacao.jar
USER aplicacao
ENTRYPOINT ["java", "-jar", "aplicacao.jar"]
