package dev.scriptor.kompose.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface KomposeCompilerData {

    val extra: List<String>

    @Serializable
    @SerialName("jvm")
    data class Jvm(
        @SerialName("jdk_home")
        val jdkHome: String? = null,
        val default: String? = null,
        val target: String? = null,
        @SerialName("java_parameters")
        val javaParameters: Boolean = false,
        @SerialName("no_jdk")
        val noJdk: Boolean = false,
        @SerialName("no_reflect")
        val noReflect: Boolean = false,
        @SerialName("no_stdlib")
        val noStdlib: Boolean = false,
        @SerialName("script_templates")
        val scriptTemplates: Set<String> = emptySet(),
        @SerialName("add_modules")
        val addModules: Set<String> = emptySet(),
        @SerialName("expose_boxed")
        val exposeBoxed: Boolean = false,
        @SerialName("nullability_annotations")
        val nullabilityAnnotations: Map<String, String> = emptyMap(),
        @SerialName("enable_preview")
        val enablePreview: Boolean = false,
        override val extra: List<String> = emptyList(),
    ) : KomposeCompilerData
}
