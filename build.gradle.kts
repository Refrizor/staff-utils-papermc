plugins {
    id("java")
}

group = "me.refrizor"
version = "1.0-SNAPSHOT"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

repositories {
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.135-stable")
    implementation("org.xerial:sqlite-jdbc:3.53.4.0")

    testImplementation("io.papermc.paper:paper-api:26.2.build.135-stable")
    testImplementation("org.mockito:mockito-core:5.23.0")
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA", "module-info.class", "META-INF/versions/**/module-info.class")
}

val packagedJar = tasks.jar

val deployDevServer by tasks.registering(Copy::class) {
    group = "deployment"
    description = "Copies the bundled plugin JAR into the local Paper dev server."

    dependsOn(packagedJar)
    from(packagedJar.flatMap { it.archiveFile })
    into(layout.projectDirectory.dir("dev-server/plugins"))
    rename { "StaffTools.jar" }
}

packagedJar.configure {
    finalizedBy(deployDevServer)
}
