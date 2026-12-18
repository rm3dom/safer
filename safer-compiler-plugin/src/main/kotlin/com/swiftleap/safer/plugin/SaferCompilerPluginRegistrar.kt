package com.swiftleap.safer.plugin

import com.swiftleap.safer.BuildInfo
import com.swiftleap.safer.compilerProjectId
import com.swiftleap.safer.plugin.checkers.UnsafeChecker
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.MessageCollectorAccess
import org.jetbrains.kotlin.config.messageCollector
import org.jetbrains.kotlin.config.reportLog
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter

/**
 * Registrar for the Safer compiler plugin.
 *
 * This class is responsible for registering the plugin's extensions with the Kotlin compiler.
 * It checks if the plugin is enabled and if the Kotlin version is compatible before registering
 * the appropriate FIR extensions.
 */
@OptIn(ExperimentalCompilerApi::class)
internal class SaferCompilerPluginRegistrar : CompilerPluginRegistrar() {
    override val pluginId: String = BuildInfo.compilerProjectId

    /**
     * Indicates that this plugin supports the K2 compiler.
     * The Safer plugin is designed to work with the K2 compiler only.
     */
    override val supportsK2: Boolean = true

    /**
     * Registers the plugin's extensions with the Kotlin compiler.
     *
     * This method is called by the Kotlin compiler during the compilation process.
     * It checks if the plugin is enabled and if the Kotlin version is compatible,
     * then registers the appropriate FIR extensions based on the plugin configuration.
     *
     * @param configuration The compiler configuration
     */
    @OptIn(MessageCollectorAccess::class)
    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        if (!PluginConfiguration.unsafeEnabled) return

        configuration.reportLog("Safer plugin registered")

        if (KotlinVersion.CURRENT.toString() != BuildInfo.kotlinVersion) {
            configuration.messageCollector.report(
                CompilerMessageSeverity.WARNING,
                """
                Safer compiler plugin requires Kotlin version ${BuildInfo.kotlinVersion} but ${KotlinVersion.CURRENT} was found.
                This could break your build.
                Update your build script to use the correct version of Kotlin or log an issue if none is available:
                plugins {
                    id("com.swiftleap.safer") version "${KotlinVersion.CURRENT}-{compatible.safer.version}"
                }
                """.trimIndent()
            )
        }

        if (PluginConfiguration.unsafeEnabled)
            FirExtensionRegistrarAdapter.registerExtension(UnsafeFirExtensionRegistrar)

        TestHooks.trigger(TestEvent.PluginLoaded)
    }
}

/**
 * FIR extension registrar for the unsafe function checking functionality.
 *
 * This registrar adds the UnsafeChecker to the Kotlin compiler's FIR pipeline
 * to check for usage of unsafe functions.
 */
private object UnsafeFirExtensionRegistrar : FirExtensionRegistrar() {
    /**
     * Configures the plugin by adding the UnsafeChecker extension.
     */
    override fun ExtensionRegistrarContext.configurePlugin() {
        +::UnsafeChecker
    }
}
