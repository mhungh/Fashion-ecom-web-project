# Tầng 1: build WAR từ source. Không cần build ở máy rồi commit file WAR.
FROM maven:3.9.16-eclipse-temurin-21-noble AS build
WORKDIR /app
COPY maven-settings.xml pom.xml ./
COPY src ./src
RUN mvn -B -ntp -s maven-settings.xml -Daether.connector.http.retryHandler.count=5 -DskipTests package \
    && cp /root/.m2/repository/org/postgresql/postgresql/*/postgresql-*.jar /app/postgresql.jar

# Tầng 2: chỉ Tomcat, driver và WAR.
FROM tomcat:10.1-jdk21-temurin-noble

ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource -Xms64m -Xmx256m"

RUN sed -i 's/<Server port="8005"/<Server port="-1"/' "$CATALINA_HOME/conf/server.xml"

RUN sed -i 's/<Connector port="8080"/<Connector port="8080" scheme="https" secure="true" proxyPort="443" proxyName="${RENDER_EXTERNAL_HOSTNAME}"/' "$CATALINA_HOME/conf/server.xml"

RUN printf '%s\n' \
    'handlers = java.util.logging.ConsoleHandler' \
    '.handlers = java.util.logging.ConsoleHandler' \
    'java.util.logging.ConsoleHandler.level = INFO' \
    'java.util.logging.ConsoleHandler.formatter = org.apache.juli.OneLineFormatter' \
    'java.util.logging.ConsoleHandler.encoding = UTF-8' \
    > "$CATALINA_HOME/conf/logging.properties"

COPY --from=build /app/postgresql.jar /usr/local/tomcat/lib/postgresql.jar
COPY --from=build /app/target/fashion-ecommerce.war /usr/local/tomcat/webapps/fashion-ecommerce.war

# Trang gốc "/" chuyển sang ứng dụng, để gõ tên miền là vào được.
RUN mkdir -p "$CATALINA_HOME/webapps/ROOT" \
    && echo '<% response.sendRedirect("/fashion-ecommerce/"); %>' > "$CATALINA_HOME/webapps/ROOT/index.jsp"

# Bảo mật: thêm header cho mọi phản hồi (filter khai báo trong conf/web.xml của Tomcat).
COPY deploy/security /tmp/security
RUN javac -cp "$CATALINA_HOME/lib/servlet-api.jar" -d /tmp/classes /tmp/security/SecurityHeadersFilter.java \
    && jar --create --file "$CATALINA_HOME/lib/security-headers.jar" -C /tmp/classes . \
    && sed -i '/^<\/web-app>/d' "$CATALINA_HOME/conf/web.xml" \
    && cat /tmp/security/web-fragment.xml >> "$CATALINA_HOME/conf/web.xml" \
    && rm -rf /tmp/security /tmp/classes

# Filter trên phải chạy trước filter đăng nhập, nên chèn thêm vào đầu web.xml của ứng dụng.
RUN cd /tmp && war="$CATALINA_HOME/webapps/fashion-ecommerce.war" \
    && jar --extract --file "$war" WEB-INF/web.xml \
    && sed -i '0,/<filter>/s##<filter><filter-name>securityHeaders</filter-name><filter-class>SecurityHeadersFilter</filter-class></filter><filter-mapping><filter-name>securityHeaders</filter-name><url-pattern>/*</url-pattern></filter-mapping>\n    <filter>#' WEB-INF/web.xml \
    && grep -q securityHeaders WEB-INF/web.xml \
    && jar --update --file "$war" WEB-INF/web.xml && rm -rf WEB-INF

# Bảo mật: trang lỗi không hiện phiên bản Tomcat và stack trace.
RUN sed -i 's#</Host>#<Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false"/></Host>#' "$CATALINA_HOME/conf/server.xml"

EXPOSE 8080

CMD ["catalina.sh", "run"]