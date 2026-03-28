plugins {
    id("java")
    id("com.gradleup.shadow") version "9.0.0-beta4"
}

group = "dev.onlynelchilling"
version = "1.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.aikar.co/content/groups/aikar/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("net.luckperms:api:5.4")
    implementation("redis.clients:jedis:5.2.0")
    implementation("co.aikar:acf-paper:0.5.1-SNAPSHOT")
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("redis.clients", "dev.onlynelchilling.redischat.libs.jedis")
    relocate("org.apache.commons.pool2", "dev.onlynelchilling.redischat.libs.pool2")
    relocate("org.json", "dev.onlynelchilling.redischat.libs.json")
    relocate("co.aikar.commands", "dev.onlynelchilling.redischat.libs.acf")
    relocate("co.aikar.locales", "dev.onlynelchilling.redischat.libs.locales")
    minimize()
}

tasks.build {
    dependsOn(tasks.shadowJar)
}