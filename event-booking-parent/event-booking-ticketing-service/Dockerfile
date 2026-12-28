FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/event-booking-ticketing-service-1.0.0-SNAPSHOT.jar app.jar
EXPOSE 8085
ENV JAVA_OPTS="-Dfile.encoding=UTF-8"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
