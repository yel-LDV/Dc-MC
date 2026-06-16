plugins {
    java
}

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://repo.codemc.io/repository/maven-releases/")
    maven("https://repo.codemc.io/repository/maven-snapshots/")
    maven("https://repo.dmulloy2.net/repository/public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:${property("spigotVersion")}")
    compileOnly("com.comphenix.protocol:ProtocolLib:${property("protocolLibVersion")}")
    implementation("org.java-websocket:Java-WebSocket:${property("javaWebsocketVersion")}")
    implementation("com.google.code.gson:gson:${property("gsonVersion")}")
    implementation(project(":botMaster-common"))
    compileOnly(project(":botMaster-api"))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}
