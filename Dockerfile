FROM maven:3-eclipse-temurin-21-noble AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src
COPY database ./database
COPY scripts ./scripts

RUN mvn -B -DskipTests package

FROM tomcat:10.1-jdk21-temurin-noble

ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -Xms64m -Xmx256m"

COPY --from=build /root/.m2/repository/org/postgresql/postgresql/42.7.5/postgresql-42.7.5.jar /usr/local/tomcat/lib/

COPY --from=build /app/target/fashion-ecommerce.war /usr/local/tomcat/webapps/fashion-ecommerce.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
