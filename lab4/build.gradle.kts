plugins {
    java
    application
    jacoco
}

group = "ua.kpi.comsys.vthreads"
version = "1.0"

repositories {
    mavenCentral()
}

tasks.withType<JavaCompile> {
    options.release.set(25)
}

application {
    mainClass.set("ua.kpi.comsys.vthreads.PerformanceBenchmarkMain")
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}
