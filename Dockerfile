
FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY src ./src
COPY public ./public

RUN mkdir -p bills out

RUN javac --add-modules jdk.httpserver -d out src/BillCalculator.java src/ElectricityBillServer.java

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "-cp", "out", "ElectricityBillServer"]
