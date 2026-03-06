# ---------- Build stage ----------
    FROM eclipse-temurin:21-jdk AS builder

    WORKDIR /app
    
    # Copy Maven wrapper and pom first (layer caching)
    COPY mvnw .
    COPY .mvn .mvn
    COPY pom.xml .
    
    RUN chmod +x mvnw
    RUN ./mvnw -q -B dependency:go-offline
    
    # Copy source and build
    COPY src src
    RUN ./mvnw -q -B clean package -DskipTests
    
    # ---------- Runtime stage ----------
    FROM eclipse-temurin:21-jre
    
    WORKDIR /app
    
    # Create non-root user (best practice)
    RUN useradd -ms /bin/bash appuser
    USER appuser
    
    # Copy jar from build stage
    COPY --from=builder /app/target/*SNAPSHOT.jar app.jar
    
    EXPOSE 8080
    
    ENTRYPOINT ["java", "-jar", "/app/app.jar"]