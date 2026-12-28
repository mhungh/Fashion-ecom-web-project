FROM tomcat:10.1-jdk21-temurin-noble

ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -Xms64m -Xmx256m"

RUN sed -i 's/<Server port="8005"/<Server port="-1"/' "$CATALINA_HOME/conf/server.xml"

RUN sed -i 's/<Connector port="8080"/<Connector port="8080" scheme="https" secure="true" proxyPort="443" proxyName="fashion-ecom-web-project.onrender.com"/' "$CATALINA_HOME/conf/server.xml"

RUN printf '%s\n' \
    'handlers = java.util.logging.ConsoleHandler' \
    '.handlers = java.util.logging.ConsoleHandler' \
    'java.util.logging.ConsoleHandler.level = INFO' \
    'java.util.logging.ConsoleHandler.formatter = org.apache.juli.OneLineFormatter' \
    'java.util.logging.ConsoleHandler.encoding = UTF-8' \
    > "$CATALINA_HOME/conf/logging.properties"

COPY deploy/render/postgresql.jar /usr/local/tomcat/lib/postgresql.jar
COPY deploy/render/fashion-ecommerce.war /usr/local/tomcat/webapps/fashion-ecommerce.war

# Trang gốc "/" chuyển sang ứng dụng, để gõ tên miền là vào được.
RUN mkdir -p "$CATALINA_HOME/webapps/ROOT" \
    && echo '<% response.sendRedirect("/fashion-ecommerce/"); %>' > "$CATALINA_HOME/webapps/ROOT/index.jsp"

EXPOSE 8080

CMD ["catalina.sh", "run"]