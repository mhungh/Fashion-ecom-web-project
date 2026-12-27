FROM tomcat:10.1-jdk21-temurin-noble

ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -Xms64m -Xmx256m"

COPY deploy/render/postgresql.jar /usr/local/tomcat/lib/postgresql.jar

COPY deploy/render/fashion-ecommerce.war /usr/local/tomcat/webapps/fashion-ecommerce.war

EXPOSE 8080

CMD ["catalina.sh", "run"]
