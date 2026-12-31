package dev.scriptor.kompose

import com.intellij.execution.executors.DefaultRunExecutor
import com.intellij.execution.target.EelTargetEnvironmentRequest
import com.intellij.execution.target.TargetEnvironmentRequest
import com.intellij.execution.target.TargetProgressIndicator
import com.intellij.execution.target.TargetedCommandLineBuilder
import com.intellij.execution.target.local.LocalTargetEnvironmentRequest
import com.intellij.openapi.externalSystem.model.ExternalSystemException
import com.intellij.openapi.externalSystem.model.ProjectSystemId
import com.intellij.openapi.externalSystem.model.execution.ExternalSystemTaskExecutionSettings
import com.intellij.openapi.externalSystem.model.settings.ExternalSystemExecutionSettings
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemExecutionAware.Companion.getEnvironmentConfigurationProvider
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil
import com.intellij.openapi.externalSystem.util.task.TaskExecutionSpec
import com.intellij.openapi.progress.EmptyProgressIndicator
import com.intellij.openapi.project.Project
import com.intellij.platform.eel.provider.getEelDescriptor
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.Channels

val KomposeSystemId = ProjectSystemId(
    "kompose",
    "Kompose",
)

object KomposeDataKey {
    const val KEY = "KEY"
    const val TARGET_PLATFORM = "TARGET_PLATFORM"
    const val KOTLIN_HOME = "KOTLIN_HOME"
    const val LANGUAGE_VERSION = "LANGUAGE_VERSION"
    const val API_VERSION = "API_VERSION"
    const val ADDITIONAL_ARGUMENTS = "ADDITIONAL_ARGUMENTS"
}

enum class KomposeTask {
    Clean,
    Compile,
    Launch,
    Package,
    PackageFat,
}

fun runKomposeTask(
    project: Project?,
    task: KomposeTask,
) {
    if (project == null)
        return

    val settings = ExternalSystemTaskExecutionSettings().apply {
        externalProjectPath = project.basePath
        externalSystemIdString = KomposeSystemId.id

        taskNames = listOf(task.name)
    }

    ExternalSystemUtil.runTask(
        TaskExecutionSpec
            .create()
            .withProject(project)
            .withSettings(settings)
            .withExecutorId(DefaultRunExecutor.EXECUTOR_ID)
            .withSystemId(KomposeSystemId)
            .build()
    )
}

fun createTargetEnvironmentRequest(project: Project): TargetEnvironmentRequest {
    val descriptor = project.getEelDescriptor()

    val configuration = EelTargetEnvironmentRequest.Configuration.create(descriptor)

    return configuration.createEnvironmentRequest(project)
}

fun createTargetEnvironmentRequest(settings: ExternalSystemExecutionSettings?): TargetEnvironmentRequest {
    val provider = settings?.getEnvironmentConfigurationProvider()
    val configuration = provider?.environmentConfiguration
    return configuration?.createEnvironmentRequest(null) ?: LocalTargetEnvironmentRequest()
}

private fun readLines(
    stream: InputStream,
    callback: (String) -> Unit,
): ByteArray {
    val channel = Channels.newChannel(stream)

    val buffer = ByteBuffer.allocate(8192)
    val output = ByteArrayOutputStream()
    val line = ByteArrayOutputStream()

    while (true) {
        buffer.clear()
        val count = channel.read(buffer)
        buffer.flip()

        while (buffer.hasRemaining()) {
            val byte = buffer.get()
            output.write(byte.toInt())

            if (byte == '\n'.code.toByte()) {
                val bytes = line.toByteArray()
                val length = if (
                    bytes.isNotEmpty() &&
                    bytes.last() == '\r'.code.toByte()
                ) {
                    bytes.size - 1
                } else {
                    bytes.size
                }

                callback(
                    bytes.decodeToString(
                        endIndex = length
                    )
                )
                line.reset()
            } else {
                line.write(byte.toInt())
            }
        }

        if (count <= 0) {
            if (line.size() > 0) {
                callback(line.toByteArray().decodeToString())
            }
            return output.toByteArray()
        }
    }
}

class KomposeProcessResult(
    val exitCode: Int,
    val stdoutBytes: ByteArray,
    val stderrBytes: ByteArray,
) {
    val stdoutString: String
        get() = stdoutBytes.decodeToString()
    val stderrString: String
        get() = stderrBytes.decodeToString()
}

fun targetProcess(
    request: TargetEnvironmentRequest,
    exe: String,
    vararg args: String,
    stdout: (String) -> Unit = {},
    stderr: (String) -> Unit = {},
    success: () -> Unit = {},
    failure: (Exception) -> Unit = {},
    workingDirectory: String,
): KomposeProcessResult {
    val commandLine = TargetedCommandLineBuilder(request).apply {
        setExePath(exe)
        addParameters(args.asList())
        setWorkingDirectory(workingDirectory)
    }

    val environment = request.prepareEnvironment(TargetProgressIndicator.EMPTY)

    val result = try {
        val process = try {
            environment.createProcess(
                commandLine.build(),
                EmptyProgressIndicator(),
            )
        } catch (e: Exception) {
            throw ExternalSystemException("failed to create process $exe [${args.joinToString(", ") { "'$it'" }}]: ${e.message}")
        }

        lateinit var stdoutBytes: ByteArray
        lateinit var stderrBytes: ByteArray

        val stdoutReader = Thread {
            stdoutBytes = readLines(process.inputStream, stdout)
        }.apply { start() }
        val stderrReader = Thread {
            stderrBytes = readLines(process.errorStream, stderr)
        }.apply { start() }

        val exitCode = process.waitFor()

        stdoutReader.join()
        stderrReader.join()

        KomposeProcessResult(
            exitCode,
            stdoutBytes,
            stderrBytes,
        )
    } finally {
        environment.shutdown()
    }

    if (result.exitCode == 0)
        success()
    else
        failure(ExternalSystemException("$exe [${args.joinToString(", ") { "'$it'" }}] failed with exit code ${result.exitCode}"))

    return result
}
