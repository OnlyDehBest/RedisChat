plugins {
    java
    id("com.gradleup.shadow") version "9.4.1"
}

group = "dev.onlynelchilling"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("net.luckperms:api:5.5")
    implementation("redis.clients:jedis:8.0.2")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")
    implementation("io.github.revxrsal:lamp.common:4.0.1")
    implementation("io.github.revxrsal:lamp.bukkit:4.0.1")
    implementation("io.github.revxrsal:lamp.brigadier:4.0.1")
    implementation("com.github.brain4j-org.brain4j:brain4j-core:2.9.1")
    implementation("com.github.brain4j-org.brain4j:brain4j-math:2.9.1")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:5.24.0")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3")
    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("net.luckperms:api:5.5")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("redis.clients", "dev.onlynelchilling.redischat.libs.jedis")
    relocate("org.apache.commons.pool2", "dev.onlynelchilling.redischat.libs.pool2")
    relocate("org.json", "dev.onlynelchilling.redischat.libs.json")
    relocate("com.github.benmanes.caffeine", "dev.onlynelchilling.redischat.libs.caffeine")
    relocate("revxrsal.commands", "dev.onlynelchilling.redischat.libs.lamp")
    relocate("org.brain4j", "dev.onlynelchilling.redischat.libs.brain4j")
    minimize {
        exclude(dependency("com.github.ben-manes.caffeine:caffeine:.*"))
        exclude(dependency("io.github.revxrsal:.*:.*"))
        exclude(dependency("com.github.brain4j-org.brain4j:.*:.*"))
    }
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
