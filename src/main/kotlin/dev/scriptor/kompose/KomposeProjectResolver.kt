package dev.scriptor.kompose

import com.intellij.execution.target.TargetEnvironmentRequest
import com.intellij.openapi.externalSystem.importing.ProjectResolverPolicy
import com.intellij.openapi.externalSystem.model.DataNode
import com.intellij.openapi.externalSystem.model.ExternalSystemException
import com.intellij.openapi.externalSystem.model.project.ProjectData
import com.intellij.openapi.externalSystem.model.settings.ExternalSystemExecutionSettings
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationEvent
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener
import com.intellij.openapi.externalSystem.service.project.ExternalSystemProjectResolver
import dev.scriptor.kompose.model.KomposeProject
import kotlinx.serialization.json.Json

class KomposeProjectResolver : ExternalSystemProjectResolver<ExternalSystemExecutionSettings> {

    override fun resolveProjectInfo(
        id: ExternalSystemTaskId,
        projectPath: String,
        isPreviewMode: Boolean,
        settings: ExternalSystemExecutionSettings?,
        resolverPolicy: ProjectResolverPolicy?,
        listener: ExternalSystemTaskNotificationListener,
    ): DataNode<ProjectData> {
        listener.onStatusChange(ExternalSystemTaskNotificationEvent(id, "Loading Kompose Project"))

        val request = createTargetEnvironmentRequest(settings)

        val model = load(projectPath, request)

        return model.toNode(id.projectSystemId, projectPath)
    }

    override fun cancelTask(
        taskId: ExternalSystemTaskId,
        listener: ExternalSystemTaskNotificationListener,
    ): Boolean {
        return false
    }

    private fun load(
        projectPath: String,
        request: TargetEnvironmentRequest,
    ): KomposeProject {
        val result = targetProcess(
            request,
            "kompose", ":model",
            workingDirectory = projectPath,
        )

        if (result.exitCode != 0)
            throw ExternalSystemException("'kompose :model' failed with exit code ${result.exitCode}:\n${result.stderrString}")

        val json = Json {
            ignoreUnknownKeys = true
        }

        return json.decodeFromString(result.stdoutString)
    }
}
