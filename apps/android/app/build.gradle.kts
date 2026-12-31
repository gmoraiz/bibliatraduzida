import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import com.google.gms.googleservices.GoogleServicesPlugin
import com.google.gms.googleservices.GoogleServicesPlugin.GoogleServicesPluginConfig
import javax.inject.Inject
import java.security.MessageDigest
import java.util.HexFormat

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val repository = rootProject.layout.projectDirectory.dir("../..")
val chapterFile = repository.file("edicoes/figueiredo/genesis/1.json")

// Aplicar somente no empacotamento de produção. O arquivo fica fora do Git.
val productionAnalytics = providers.gradleProperty("estatisticasProducao").orNull == "true"
if (productionAnalytics) {
    check(file("src/release/google-services.json").isFile) {
        "Para publicar com estatísticas, instale app/src/release/google-services.json."
    }
    apply(plugin = "com.google.gms.google-services")
    extensions.configure<GoogleServicesPluginConfig> {
        missingGoogleServicesStrategy = GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
    }
}

abstract class PrepareReaderAssets : DefaultTask() {
    @get:Input abstract val revision: Property<Long>
    private val noteDiagrams = setOf(
        "figueiredo/lucas/3-nota-5-p312.png",
        "figueiredo/lucas/3-nota-5-p313.png",
    )
    @get:Internal abstract val editions: DirectoryProperty
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val labels: RegularFileProperty
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val readerFiles: FileTree
        get() = editions.asFileTree.matching {
            include("index.json", "*/*/*.json")
            include(noteDiagrams)
        }

    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty
    // Somente a presença dos fac-símiles afeta os atalhos. Não empacotar os PDFs.
    @get:Input
    val introductions: List<String>
        get() = editions.asFileTree.matching { include("*/*/introducao.pdf") }
            .map { "/edicoes/" + it.relativeTo(editions.get().asFile).invariantSeparatorsPath }.sorted()
    @get:Inject abstract val fileOps: FileSystemOperations
    private val inlineCall = Regex("""<sup data-nota="([\w-]+)">""")

    // Apenas os cabeçalhos e os rodapés a que eles remetem. Não copiar versículos
    // nem usar a epígrafe no lugar de um sumário ausente.
    private fun summary(chapter: Map<*, *>, path: String): Map<String, Any> {
        val keys = mutableSetOf<String>()
        fun heading(section: Map<*, *>): MutableMap<String, Any> {
            val fields = mutableMapOf<String, Any>()
            for (name in listOf("sumario", "sumarioNota", "sumarioNotaSinal")) {
                val value = section[name] as? String ?: continue
                if (value.isNotEmpty()) fields[name] = value
            }
            (fields["sumarioNota"] as? String)?.let { keys.add(it) }
            (fields["sumario"] as? String)?.let { text ->
                for (call in inlineCall.findAll(text)) keys.add(call.groupValues[1])
            }
            return fields
        }

        val entry = heading(chapter)
        (chapter["bis"] as? Map<*, *>)?.let { bis ->
            val section = heading(bis)
            bis["titulo"]?.let { section["titulo"] = it }
            bis["tituloEmItalico"]?.let { section["tituloEmItalico"] = it }
            if (section.isNotEmpty()) entry["bis"] = section
        }
        if (keys.isNotEmpty()) {
            val notes = chapter["notas"] as? Map<*, *>
            entry["notas"] = keys.associateWith { key ->
                notes?.get(key) ?: error("Nota de sumário ausente em $path: $key")
            }
        }
        return entry
    }

    @TaskAction
    fun prepare() {
        val selected = mutableSetOf<String>()
        val parser = JsonSlurper()
        fun read(path: String): Any {
            check(selected.add(path)) { "Entrada repetida no acervo: $path" }
            val file = editions.file(path).get().asFile
            check(file.isFile) { "Arquivo ausente: $file" }
            return try {
                parser.parse(file, "UTF-8") ?: error("Conteúdo nulo")
            } catch (e: Exception) {
                throw GradleException("JSON inválido em $file", e)
            }
        }

        val catalog = read("index.json") as List<*>
        val available = introductions.toSet()
        val linkedPdf = Regex("""href="(/edicoes/[^"]+/introducao\.pdf)"""")
        // Os nomes curtos da interface (p. ex., “1 João”) são comuns às quatro edições.
        // Os títulos integrais, grupos, ordem e texto vêm exclusivamente de edicoes/.
        val titles = Regex("""\bid:\s*'([^']+)',\s*tituloIndice:\s*'([^']+)'""")
            .findAll(labels.get().asFile.readText()).associate { it.groupValues[1] to it.groupValues[2] }
        val navigation = mutableListOf<Map<String, Any>>()
        val indexes = mutableMapOf<String, String>()
        val hashes = mutableMapOf<String, String>()
        val editionIds = mutableSetOf<String>()
        check(catalog.isNotEmpty()) { "Catálogo vazio" }
        for (entry in catalog) {
            val edition = entry as Map<*, *>
            val id = edition["id"] as String
            check(id.matches(Regex("[a-z0-9-]+")) && editionIds.add(id)) { "Edição inválida ou repetida: $id" }
            val books = edition["livros"] as List<*>
            val bookList = mutableListOf<Map<*, *>>()
            check(books.isNotEmpty()) { "Edição sem livros: $id" }
            val indexPattern = Regex("edicoes/$id/([a-z0-9-]+)/index[.]json")
            for (index in books) {
                val bookId = indexPattern.matchEntire(index as String)?.groupValues?.get(1)
                    ?: error("Caminho de livro inválido em $id: $index")
                val book = read("$id/$bookId/index.json") as Map<*, *>
                val numbers = book["capitulos"] as List<*>
                check(book["id"] == bookId && numbers.isNotEmpty()) { "Índice incompatível ou vazio: $index" }
                val fields = listOf("id", "titulo", "tituloIndice", "abreviacao", "grupo", "testamento", "capitulos")
                val intro = book["introducao"] as? String ?: ""
                val shared = linkedPdf.find(intro)?.groupValues?.get(1)
                val pdf = shared ?: "/edicoes/$id/$bookId/introducao.pdf"
                // Como no índice web, as remissões curtas já trazem o próprio link.
                bookList += book.filterKeys { it in fields } + mapOf(
                    "nomeIndice" to (titles[bookId] ?: error("Livro sem nome no catálogo de navegação: $bookId")),
                    "temIntroducao" to intro.isNotBlank(),
                    "pdfIntroducao" to if (pdf in available && (shared == null || intro.length > 4000)) pdf.replaceFirst("/edicoes/", "/pdfs/") else "",
                )
                val summaries = mutableMapOf<String, Map<String, Any>>()
                for (number in numbers) {
                    check(number is Int && number > 0) { "Número inválido em $index: $number" }
                    val path = "$id/$bookId/$number.json"
                    val chapter = read(path) as Map<*, *>
                    val verses = chapter["versiculos"] as? List<*>
                    check(chapter["num"] == number && verses?.any {
                        val verse = it as? Map<*, *> ?: return@any false
                        verse["n"] is Int && !(verse["texto"] as? String).isNullOrBlank()
                    } == true) { "Capítulo vazio ou com número incorreto: $path" }
                    val entry = summary(chapter, path)
                    if (entry.isNotEmpty()) summaries[number.toString()] = entry
                }
                indexes["sumarios/$id/$bookId.json"] = JsonOutput.toJson(summaries)
                val digest = MessageDigest.getInstance("SHA-256")
                for (name in listOf("index") + numbers.map { it.toString() }) {
                    val source = editions.file("$id/$bookId/$name.json").get().asFile
                    digest.update(source.readText().replace("\r\n", "\n").toByteArray())
                    digest.update(0.toByte())
                }
                hashes["$id/$bookId"] = HexFormat.of().formatHex(digest.digest())
            }
            navigation += mapOf("id" to id, "edicao" to edition["edicao"] as String,
                "idioma" to edition["idioma"] as String, "livros" to bookList)
        }

        // Só os dois esquemas da nota de Lucas acompanham os textos no APK.
        for (path in noteDiagrams) {
            check(editions.file(path).get().asFile.isFile) { "Diagrama ausente: $path" }
            selected += path
        }
        // Sincronizar somente os caminhos referenciados, inclusive após remoções no catálogo.
        fileOps.sync {
            from(readerFiles) {
                into("edicoes")
                exclude { !it.isDirectory && it.path !in selected }
            }
            into(outputDirectory)
            includeEmptyDirs = false
        }
        // Na abertura, ler só o índice compacto em vez das 292 introduções.
        outputDirectory.file("navegacao.json").get().asFile.writeText(JsonOutput.toJson(navigation))
        outputDirectory.file("revisao.json").get().asFile.writeText(JsonOutput.toJson(
            mapOf("revision" to revision.get(), "books" to hashes)))
        for ((path, json) in indexes) {
            val file = outputDirectory.file(path).get().asFile
            file.parentFile.mkdirs()
            file.writeText(json)
        }
    }
}

// O calendário e os recortes são calculados pelos mesmos módulos usados no site.
abstract class PrepareLiturgyAssets : DefaultTask() {
    @get:Input abstract val node: Property<String>
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val script: RegularFileProperty
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty
    @get:Inject abstract val commands: ExecOperations
    @get:Inject abstract val fileOps: FileSystemOperations

    @TaskAction
    fun prepare() {
        fileOps.delete { delete(outputDirectory) }
        commands.exec { commandLine(node.get(), script.get().asFile, outputDirectory.get().asFile) }
    }
}

// Exemplares reais somente no APK de instrumentação. Os testes funcionam em modo avião.
abstract class PrepareSourceSamples : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val samples: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty
    @get:Inject abstract val fileOps: FileSystemOperations

    @TaskAction
    fun copySamples() {
        fileOps.sync {
            from(samples)
            into(outputDirectory)
            includeEmptyDirs = false
        }
    }
}

android {
    namespace = "com.bibliatraduzida"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.bibliatraduzida"
        // A Proteção Automática do Google Play exige API 24. O APK direto ainda aceita a 23.
        minSdk = if (providers.gradleProperty("googlePlay").orNull == "true") 24 else 23
        targetSdk = 37
        versionCode = 13
        versionName = "1.0.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions.unitTests.isIncludeAndroidResources = true

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += "release"
        }
    }
    sourceSets {
        for (type in listOf("debug", "benchmark", "release")) {
            val analytics = type == "release" && productionAnalytics
            getByName(type).kotlin.directories.add(if (analytics) "src/analytics/java" else "src/noAnalytics/java")
            if (analytics) getByName(type).manifest.srcFile("src/analytics/AndroidManifest.xml")
        }
    }
}

androidComponents.onVariants { variant ->
    val name = variant.name.replaceFirstChar { it.uppercase() }
    val task = tasks.register<PrepareReaderAssets>("prepare${name}ReaderAssets") {
        editions.set(repository.dir("edicoes"))
        revision.set(providers.exec {
            workingDir(repository)
            commandLine("git", "show", "-s", "--format=%ct", "HEAD")
        }.standardOutput.asText.map { it.trim().toLong() })
        labels.set(repository.file("src/data/catalog.js"))
    }
    variant.sources.assets?.addGeneratedSourceDirectory(task, PrepareReaderAssets::outputDirectory)
    val liturgy = tasks.register<PrepareLiturgyAssets>("prepare${name}LiturgyAssets") {
        node.set(providers.gradleProperty("nodeExecutable").orElse("node"))
        script.set(repository.file("apps/android/scripts/liturgia.mjs"))
        sources.from(repository.dir("scripts/liturgia"), repository.dir("shared/liturgia"),
            repository.file("src/utils/render.js"),
            repository.dir("edicoes/figueiredo").asFileTree.matching { include("*/*.json") })
    }
    variant.sources.assets?.addGeneratedSourceDirectory(liturgy, PrepareLiturgyAssets::outputDirectory)
    variant.androidTest?.sources?.assets?.let { assets ->
        val prepareSamples = tasks.register<PrepareSourceSamples>("prepare${name}SourceSamples") {
            samples.from(repository.dir("edicoes").asFileTree.matching {
                include("figueiredo/genesis/1.pdf", "figueiredo-original/genesis/1.pdf",
                    "figueiredo/genesis/introducao.pdf", "figueiredo-original/romanos/6.pdf")
            })
        }
        assets.addGeneratedSourceDirectory(prepareSamples, PrepareSourceSamples::outputDirectory)
    }
    tasks.withType<Test>().matching { it.name == "test${name}UnitTest" }.configureEach {
        val assets = task.flatMap { it.outputDirectory }
        inputs.dir(assets)
        systemProperty("reader.assets", assets.get().asFile.absolutePath)
        val liturgyAssets = liturgy.flatMap { it.outputDirectory }
        inputs.dir(liturgyAssets)
        systemProperty("liturgy.assets", liturgyAssets.get().asFile.absolutePath)
    }
}

tasks.withType<Test>().configureEach {
    val theme = repository.file("shared/tema.json").asFile
    inputs.file(theme)
    systemProperty("shared.theme", theme.absolutePath)
    inputs.files(repository.dir("edicoes").asFileTree.matching { include("index.json", "*/*/*.json") })
    systemProperty("chapter.file", chapterFile.asFile.absolutePath)
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    systemProperty("reader.screenshots", layout.buildDirectory.dir("screenshots").get().asFile.absolutePath)
    maxHeapSize = "1536m"
}

dependencies {
    if (productionAnalytics) {
        // A série 35 exige API 24. O APK de distribuição direta suporta a 23.
        add("releaseImplementation", platform("com.google.firebase:firebase-bom:34.19.0"))
        add("releaseImplementation", "com.google.firebase:firebase-analytics")
    }
    val composeBom = platform("androidx.compose:compose-bom:2026.03.00")
    implementation(composeBom)
    implementation("androidx.work:work-runtime:2.10.5")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.18.1")

    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    // A versão transitiva do Compose Test usa InputManager.getInstance, ausente na API 37.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
