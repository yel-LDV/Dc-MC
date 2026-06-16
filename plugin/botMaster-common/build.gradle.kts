plugins {
    java
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

dependencies {
    implementation("com.google.code.gson:gson:${property("gsonVersion")}")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}
