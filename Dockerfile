FROM maven:3.9-eclipse-temurin-17 AS derleme
WORKDIR /proje
COPY pom.xml .
COPY src/main src/main
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --create-home medihale
WORKDIR /home/medihale
COPY --from=derleme /proje/target/classes classes
COPY --from=derleme /proje/target/lib lib
USER medihale
ARG SURUM=yerel
ENV SURUM=$SURUM
EXPOSE 8080
CMD ["java", "-cp", "classes:lib/*", "com.medihale.Uygulama"]
