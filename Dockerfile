FROM maven:3.9.16-eclipse-temurin-21-noble AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src
COPY database ./database
COPY scripts ./scripts

RUN --mount=type=cache,target=/root/.m2/repository mvn -B -ntp -DskipTests package && cp /root/.m2/repository/org/postgresql/postgresql/42.7.5/postgresql-42.7.5.jar /app/postgresql.jar

FROM tomcat:10.1-jdk21-temurin-noble

ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -Xms64m -Xmx256m"

COPY --from=build /app/postgresql.jar /usr/local/tomcat/lib/postgresql.jar

COPY --from=build /app/target/fashion-ecommerce.war /usr/local/tomcat/webapps/fashion-ecommerce.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
