package dev.scriptor.kompose

import com.intellij.execution.target.EelTargetEnvironmentRequest
import com.intellij.execution.target.TargetEnvironmentConfiguration
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTask
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemExecutionAware
import com.intellij.openapi.externalSystem.service.execution.TargetEnvironmentConfigurationProvider
import com.intellij.openapi.project.Project
import com.intellij.platform.eel.provider.LocalEelDescriptor
import com.intellij.platform.eel.provider.getEelDescriptor
import com.intellij.util.PathMapper

class KomposeExecutionAware : ExternalSystemExecutionAware {

    override fun prepareExecution(
        task: ExternalSystemTask,
        externalProjectPath: String,
        isPreviewMode: Boolean,
        taskNotificationListener: ExternalSystemTaskNotificationListener,
        project: Project,
    ) {
    }

    override fun getEnvironmentConfigurationProvider(
        projectPath: String,
        isPreviewMode: Boolean,
        project: Project,
    ): TargetEnvironmentConfigurationProvider? {
        val descriptor = project.getEelDescriptor()

        if (descriptor is LocalEelDescriptor)
            return null

        val configuration = EelTargetEnvironmentRequest.Configuration.create(descriptor)

        return object : TargetEnvironmentConfigurationProvider {
            override val environmentConfiguration: TargetEnvironmentConfiguration = configuration
            override val pathMapper: PathMapper? = null
        }
    }
}
